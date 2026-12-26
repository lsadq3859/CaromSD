const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_champ_1";
const BOB_UID = "bob_champ_2";
const EVE_UID = "eve_intruder_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("leaderboard").where("publicVisible", "==", true).get());
  await assertFails(db.collection("rooms").where("status", "==", "WAITING").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Ghost",
      level: 1,
      xp: 0,
      coins: 5000,
      gems: 100,
      wins: 0,
      losses: 0,
      rankTier: "BRONZE",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("PlayerProfile: starter create & cosmetic update succeed; economy/progression spoofing denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Forged economy/level values on create MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Cheater",
      level: 45,
      xp: 3250,
      coins: 250750,
      gems: 8750,
      wins: 850,
      losses: 0,
      carromStage: 12,
      poolStage: 18,
      rankTier: "PLATINUM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid starter-defaults create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "ProPlayer",
      countryCode: "EG",
      avatarId: "champion_1",
      frameId: "gold_royal",
      level: 1,
      xp: 0,
      coins: 0,
      gems: 0,
      wins: 0,
      losses: 0,
      carromStage: 1,
      poolStage: 1,
      equippedCueId: "cue_royal_gold",
      equippedStrikerId: "striker_navy_star",
      equippedTableId: "table_emerald",
      rankTier: "BRONZE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Legitimate cosmetic/identity update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "ProPlayerEG",
      avatarId: "champion_2",
      equippedTableId: "table_classic",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client tampering with ANY economy or progression field MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gems: 50000,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 99,
      xp: 50000,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 500,
      losses: 0,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      carromStage: 100,
      rankTier: "LEGEND",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "FutureUser",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      username: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Leaderboard: starter create & cosmetic update succeed; rating/wins/rank spoofing denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Forged rating/rank on create MUST FAIL
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Cheater",
      countryCode: "SA",
      avatarId: "champion_1",
      level: 45,
      wins: 850,
      losses: 0,
      rating: 9999,
      rankTier: "DIAMOND",
      publicVisible: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid starter-defaults leaderboard create succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "ProPlayer",
      countryCode: "SA",
      avatarId: "champion_1",
      level: 1,
      wins: 0,
      losses: 0,
      rating: 1000,
      rankTier: "BRONZE",
      publicVisible: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid identity update succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      username: "ProPlayerSA",
      publicVisible: true,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Owner cannot spoof own rating/wins/level/rankTier
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      rating: 5000,
      updatedAt: new Date(Date.now() - 700),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      wins: 999,
      level: 80,
      rankTier: "LEGEND",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      username: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rooms: host creates, guest joins, members play, terminal lock enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_abc123").set({
      roomCode: "ABC123",
      hostUid: ALICE_UID,
      hostName: "ProPlayer",
      hostLevel: 45,
      memberUids: [ALICE_UID],
      gameMode: "POOL_8BALL",
      roomPrivacy: "PRIVATE",
      status: "WAITING",
      turnUid: ALICE_UID,
      shotSeq: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered waiting query works; unfiltered rejected
  await assertSucceeds(aliceDb.collection("rooms").where("status", "==", "WAITING").get());
  await assertFails(eveDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_abc123").update({
      guestUid: BOB_UID,
      guestName: "Ahmed",
      guestLevel: 38,
      memberUids: [ALICE_UID, BOB_UID],
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Eve cannot read or hijack playing room
  await assertFails(eveDb.collection("rooms").doc("room_abc123").get());
  await assertFails(
    eveDb.collection("rooms").doc("room_abc123").update({
      turnUid: EVE_UID,
      shotSeq: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Preset chat message works for member
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_abc123").collection("messages").doc("m1").set({
      senderUid: ALICE_UID,
      senderName: "ProPlayer",
      presetKey: "chat_good_luck",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Finish match
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_abc123").update({
      turnUid: BOB_UID,
      shotSeq: 1,
      lastShotPayload: "0.25,0.9,0,0",
      status: "FINISHED",
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock blocks post-finish update
  await assertFails(
    bobDb.collection("rooms").doc("room_abc123").update({
      winnerUid: BOB_UID,
      shotSeq: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Expansion: Clubs CRUD, public spectate read-only, liveConfig read-only, and write-only reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates a public club
  await assertSucceeds(
    aliceDb.collection("clubs").doc("club_royals").set({
      name: "Cairo Royals",
      tag: "CRYL",
      emblem: "👑",
      countryCode: "EG",
      description: "Champions of both games",
      leaderUid: ALICE_UID,
      leaderName: "Alice",
      memberCount: 1,
      trophies: 0,
      weeklyPoints: 0,
      publicJoin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Bob joins as himself; cannot spoof Alice
  await assertSucceeds(
    bobDb.collection("clubs").doc("club_royals").collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "Bob",
      role: "MEMBER",
      level: 20,
      contribution: 0,
      joinedAt: now,
    })
  );
  await assertFails(
    eveDb.collection("clubs").doc("club_royals").collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Spoof",
      role: "LEADER",
      level: 1,
      contribution: 0,
      joinedAt: now,
    })
  );
  // Bob cannot delete Alice's club
  await assertFails(bobDb.collection("clubs").doc("club_royals").delete());

  // Public spectate room allows read-only spectate, forbids hijacking
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_pub99").set({
      roomCode: "PUB999",
      hostUid: ALICE_UID,
      hostName: "Alice",
      hostLevel: 30,
      memberUids: [ALICE_UID],
      gameMode: "CARROM_CLASSIC",
      roomPrivacy: "PUBLIC",
      status: "WAITING",
      turnUid: ALICE_UID,
      shotSeq: 0,
      publicSpectate: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_pub99").update({
      guestUid: BOB_UID,
      guestName: "Bob",
      guestLevel: 25,
      memberUids: [ALICE_UID, BOB_UID],
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(eveDb.collection("rooms").doc("room_pub99").get());
  await assertSucceeds(
    eveDb.collection("rooms").where("status", "==", "PLAYING").where("publicSpectate", "==", true).get()
  );
  await assertFails(
    eveDb.collection("rooms").doc("room_pub99").update({
      turnUid: EVE_UID,
      shotSeq: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // LiveConfig is read-only for clients
  await assertFails(aliceDb.collection("liveConfig").doc("current").set({ seasonTitleEn: "Hacked" }));

  // Safety reports are write-only
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetName: "CheaterX",
      reason: "UNFAIR_PLAY",
      details: "Suspicious behavior",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").get());
});

test("Security: Server-issued Gift Inbox and locked adminAuditLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Clients cannot forge gifts
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").set({
      titleAr: "هدية مزيفة",
      titleEn: "Fake",
      rewardCoins: 999999,
      rewardGems: 9999,
      claimed: false,
      createdAt: now,
    })
  );

  // Seed gift via privileged rules-disabled admin context
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("gifts").doc("g1").set({
      titleAr: "هدية ملكية",
      titleEn: "Royal Gift",
      rewardCoins: 5000,
      rewardGems: 50,
      claimed: false,
      createdAt: now,
    });
  });

  // Owner can read & claim once; cannot tamper with rewardCoins or re-claim; Bob denied
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").update({
      rewardCoins: 999999,
      claimed: true,
      claimedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").update({
      claimed: true,
      claimedAt: now,
    })
  );
  // Cannot re-claim or delete
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").update({
      claimed: true,
      claimedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g1").delete());

  // adminAuditLogs is completely locked to clients
  await assertFails(aliceDb.collection("adminAuditLogs").doc("log1").get());
  await assertFails(aliceDb.collection("adminAuditLogs").doc("log1").set({ action: "spoof" }));
});

test("Super Admin: verified owner can inspect players, grant/cancel unclaimed gifts, and append immutable audit logs", async () => {
  const OWNER_UID = "owner_super_admin";
  const OWNER_EMAIL = "alzwahrysadq@gmail.com";
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedUnverifiedDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Seed Alice profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      playerCode: "CB-1001",
      level: 1,
      xp: 0,
      coins: 0,
      gems: 0,
      wins: 0,
      losses: 0,
      rankTier: "BRONZE",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unverified email spoofing owner email MUST BE DENIED
  await assertFails(spoofedUnverifiedDb.collection("users").get());
  await assertFails(
    spoofedUnverifiedDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_bad").set({
      titleAr: "مزيفة",
      titleEn: "Bad",
      rewardCoins: 100,
      rewardGems: 0,
      claimed: false,
      issuedBy: "spoof_uid",
      createdAt: now,
    })
  );

  // Regular player cannot list users or send gifts
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_self").set({
      titleAr: "ذاتية",
      titleEn: "Self",
      rewardCoins: 500,
      rewardGems: 0,
      claimed: false,
      issuedBy: ALICE_UID,
      createdAt: now,
    })
  );

  // Verified owner can read/list players
  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).get());

  // Verified owner cannot directly overwrite player coins on users/{uid}
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).update({
      coins: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified owner cannot send out-of-bounds gift or pre-claimed gift
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_huge").set({
      titleAr: "ضخمة",
      titleEn: "Huge",
      rewardCoins: 5000000,
      rewardGems: 0,
      claimed: false,
      issuedBy: OWNER_UID,
      createdAt: now,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_preclaimed").set({
      titleAr: "مستلمة",
      titleEn: "Preclaimed",
      rewardCoins: 100,
      rewardGems: 0,
      claimed: true,
      issuedBy: OWNER_UID,
      createdAt: now,
    })
  );

  // Valid gift grant by verified owner succeeds
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_owner_1").set({
      titleAr: "هدية المالك",
      titleEn: "Owner Gift",
      rewardCoins: 5000,
      rewardGems: 50,
      claimed: false,
      issuedBy: OWNER_UID,
      note: "فوز بالمسابقة",
      createdAt: now,
    })
  );

  // Valid immutable audit log append succeeds; update/delete denied even for owner
  await assertSucceeds(
    ownerDb.collection("adminAuditLogs").doc("log_owner_1").set({
      adminUid: OWNER_UID,
      action: "SEND_GIFT",
      targetUid: ALICE_UID,
      targetName: "Alice",
      coins: 5000,
      gems: 50,
      note: "فوز بالمسابقة",
      createdAt: now,
    })
  );
  await assertSucceeds(ownerDb.collection("adminAuditLogs").doc("log_owner_1").get());
  await assertFails(ownerDb.collection("adminAuditLogs").doc("log_owner_1").update({ coins: 0 }));
  await assertFails(ownerDb.collection("adminAuditLogs").doc("log_owner_1").delete());

  // Owner can cancel unclaimed gift
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_owner_1").delete()
  );

  // Owner cannot delete an already-claimed gift
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_owner_2").set({
      titleAr: "هدية ثانية",
      titleEn: "Second Gift",
      rewardCoins: 1000,
      rewardGems: 10,
      claimed: false,
      issuedBy: OWNER_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_owner_2").update({
      claimed: true,
      claimedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(ALICE_UID).collection("gifts").doc("g_owner_2").delete()
  );
});

