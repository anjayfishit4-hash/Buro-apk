const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const OWNER_UID = "vyro_owner_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("banned", "==", false).get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("admin_logs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_v",
      displayName: "Alice",
      role: "USER",
      banned: false,
      restricted: false,
      privateAccount: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile creation enforces USER role, prevents privilege escalation, and isolates PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Valid USER creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_vyro",
      displayName: "Alice V",
      bio: "Hello VYRO",
      avatarUrl: "",
      role: "USER",
      verifiedBlue: false,
      vipBadge: false,
      starBadge: false,
      ownerBadge: false,
      customBadges: [],
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      videosCount: 0,
      warningCount: 0,
      banned: false,
      restricted: false,
      privateAccount: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned SUPER_OWNER or verifiedBlue
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_hack",
      displayName: "Bob",
      role: "SUPER_OWNER",
      verifiedBlue: true,
      banned: false,
      restricted: false,
      privateAccount: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject normal user escalating verifiedBlue via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verifiedBlue: true,
      updatedAt: pastDate(500),
    })
  );

  // Private info isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      notifyLikes: true,
      notifyComments: true,
      notifyFollows: true,
      notifyMessages: true,
      notifySystem: true,
      blockedUserIds: [],
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
});

test("Posts, comments, likes, and filtered queries enforce parity and deny unfiltered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_vyro",
      authorDisplayName: "Alice V",
      authorAvatarUrl: "",
      authorVerifiedBlue: false,
      authorVipBadge: false,
      authorStarBadge: false,
      authorOwnerBadge: false,
      authorCustomBadges: [],
      mediaType: "TEXT",
      caption: "First post on #vyro!",
      mediaUrls: [],
      videoThumbnailUrl: "",
      hashtags: ["vyro"],
      mentions: [],
      likesCount: 0,
      commentsCount: 0,
      repostsCount: 0,
      viewsCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching rule succeeds
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered top-level query fails
  await assertFails(bobDb.collection("posts").get());

  // Bob can like & increment likesCount, but cannot edit caption
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hacked caption",
      updatedAt: pastDate(500),
    })
  );

  // Bob can add comment
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorUsername: "bob_v",
      authorDisplayName: "Bob",
      authorAvatarUrl: "",
      authorVerifiedBlue: false,
      authorVipBadge: false,
      authorStarBadge: false,
      authorOwnerBadge: false,
      authorCustomBadges: [],
      text: "Nice post!",
      createdAt: now,
    })
  );
});

test("Chat threads and messages isolate non-members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext("outsider_uid").firestore();
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      memberUids: [ALICE_UID, BOB_UID],
      participantAId: ALICE_UID,
      participantAName: "Alice",
      participantAAvatar: "",
      participantBId: BOB_UID,
      participantBName: "Bob",
      participantBAvatar: "",
      lastMessageText: "Hey!",
      lastMessageSenderId: ALICE_UID,
      lastMessageAt: now,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m_1").set({
      chatId,
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Hey!",
      mediaType: "TEXT",
      mediaUrl: "",
      status: "SENT",
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(outsiderDb.collection("chats").doc(chatId).get());
  await assertFails(
    outsiderDb.collection("chats").doc(chatId).collection("messages").doc("m_1").get()
  );
});

test("Super Owner one-time claim, privilege enforcement, badges, and audit logs", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  // First-time claim succeeds
  await assertSucceeds(
    ownerDb.collection("system_config").doc("owner").set({
      ownerUid: OWNER_UID,
      username: "vyro_official",
      displayName: "VYRO OFFICIAL",
      initializedAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("system_config").doc("owner_auth").set({
      ownerUid: OWNER_UID,
      passwordHash: "hashed_base64_value_1234567890",
      passwordSalt: "salt_base64_1234",
      updatedAt: now,
    })
  );

  // Second claim by Alice fails & Alice cannot read owner_auth
  await assertFails(aliceDb.collection("system_config").doc("owner_auth").get());
  await assertFails(
    aliceDb.collection("system_config").doc("owner").set({
      ownerUid: ALICE_UID,
      username: "vyro_official",
      displayName: "Fake",
      initializedAt: now,
      updatedAt: now,
    })
  );

  // Create Alice profile so Owner can verify her
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_vyro",
      displayName: "Alice V",
      role: "USER",
      verifiedBlue: false,
      banned: false,
      restricted: false,
      privateAccount: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super Owner can grant verifiedBlue and create custom badge + admin log
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).update({
      verifiedBlue: true,
      vipBadge: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    ownerDb.collection("custom_badges").doc("badge_founder").set({
      name: "Founder",
      colorHex: "#A855F7",
      shape: "CROWN",
      createdBy: OWNER_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_logs").doc("log_1").set({
      actorId: OWNER_UID,
      actorUsername: "vyro_official",
      action: "GRANT_VERIFIED",
      targetType: "USER",
      targetId: ALICE_UID,
      details: "Granted Blue Verified and VIP badge",
      createdAt: now,
    })
  );

  // Alice cannot write custom badges or read admin_logs
  await assertFails(aliceDb.collection("admin_logs").get());
  await assertFails(
    aliceDb.collection("custom_badges").doc("badge_fake").set({
      name: "Fake",
      colorHex: "#FFFFFF",
      shape: "STAR",
      createdBy: ALICE_UID,
      createdAt: now,
    })
  );
});
