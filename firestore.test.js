const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_host_01";
const BOB_UID = "bob_guest_02";
const CHARLIE_UID = "charlie_outsider_03";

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

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("stages").get());
  await assertFails(unauthDb.collection("stage_codes").doc("KOPI24").get());
  await assertFails(
    unauthDb.collection("stages").doc("stage_1").set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      cafeName: "Kopi Senja",
      title: "Acoustic Night",
      performerName: "Senja Trio",
      joinCode: "KOPI24",
      status: "live",
      acceptingRequests: true,
      memberUids: [ALICE_UID],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    unauthDb.collection("stages").doc("stage_1").collection("requests").get()
  );
});

test("Host can create stage + stage_code atomically and list own stages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("stages").doc("stage_1"), {
    hostUid: ALICE_UID,
    hostName: "Alice",
    cafeName: "Kopi Senja",
    title: "Friday Acoustic Night",
    performerName: "Senja Duo",
    joinCode: "KOPI24",
    status: "live",
    acceptingRequests: true,
    memberUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("stage_codes").doc("KOPI24"), {
    stageId: "stage_1",
    hostUid: ALICE_UID,
    cafeName: "Kopi Senja",
    title: "Friday Acoustic Night",
    status: "live",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Scoped Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("stages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("stages").get());
  await assertFails(aliceDb.collection("stage_codes").get());

  // Reject ghost `id` field and future timestamp
  await assertFails(
    aliceDb.collection("stages").doc("stage_bad_id").set({
      id: "stage_bad_id",
      hostUid: ALICE_UID,
      hostName: "Alice",
      cafeName: "Kopi Senja",
      title: "Bad",
      performerName: "Band",
      joinCode: "BAD123",
      status: "live",
      acceptingRequests: true,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("stages").doc("stage_future").set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      cafeName: "Kopi Senja",
      title: "Future",
      performerName: "Band",
      joinCode: "FUT123",
      status: "live",
      acceptingRequests: true,
      memberUids: [ALICE_UID],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Guest can lookup join code, join stage, submit request, edit queued request, and toggle upvote", async () => {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stages").doc("stage_1").set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      cafeName: "Kopi Senja",
      title: "Friday Acoustic Night",
      performerName: "Senja Duo",
      joinCode: "KOPI24",
      status: "live",
      acceptingRequests: true,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("stage_codes").doc("KOPI24").set({
      stageId: "stage_1",
      hostUid: ALICE_UID,
      cafeName: "Kopi Senja",
      title: "Friday Acoustic Night",
      status: "live",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Bob looks up KOPI24 and joins stage_1
  await assertSucceeds(bobDb.collection("stage_codes").doc("KOPI24").get());
  await assertSucceeds(
    bobDb.collection("stages").doc("stage_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(4000),
    })
  );

  // Charlie (not in memberUids) cannot submit a request
  await assertFails(
    charlieDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_charlie")
      .set({
        stageId: "stage_1",
        stageHostUid: ALICE_UID,
        requesterUid: CHARLIE_UID,
        requesterName: "Charlie",
        songTitle: "Hati-Hati di Jalan",
        artistName: "Tulus",
        status: "queued",
        upvoteCount: 1,
        upvoterUids: [CHARLIE_UID],
        visibility: "live",
        createdAt: pastDate(3000),
        updatedAt: pastDate(3000),
      })
  );

  // Bob submits a valid Kotlin-aligned request
  await assertSucceeds(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .set({
        stageId: "stage_1",
        stageHostUid: ALICE_UID,
        requesterUid: BOB_UID,
        requesterName: "Bob",
        tableNumber: "Meja 04",
        songTitle: "Monokrom",
        artistName: "Tulus",
        dedication: "Buat teman-teman meja 4",
        vibeTag: "Akustik",
        status: "queued",
        upvoteCount: 1,
        upvoterUids: [BOB_UID],
        visibility: "live",
        createdAt: pastDate(3000),
        updatedAt: pastDate(3000),
      })
  );

  // Bob observes live requests with matching query filter
  await assertSucceeds(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .where("visibility", "==", "live")
      .get()
  );

  // Bob edits his own queued request
  await assertSucceeds(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        songTitle: "Sepatu",
        artistName: "Tulus",
        updatedAt: pastDate(2000),
      })
  );

  // Bob cannot promote his own song to playing or inflate upvoteCount
  await assertFails(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        status: "playing",
        updatedAt: pastDate(1500),
      })
  );
  await assertFails(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        upvoteCount: 10,
        upvoterUids: [BOB_UID, ALICE_UID],
        updatedAt: pastDate(1500),
      })
  );

  // Host (Alice) upvotes Bob's request cleanly (+1)
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        upvoteCount: 2,
        upvoterUids: [BOB_UID, ALICE_UID],
        updatedAt: pastDate(1000),
      })
  );
});

test("Host manages Now Playing, terminal status lock, and repertoire", async () => {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stages").doc("stage_1").set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      cafeName: "Kopi Senja",
      title: "Friday Acoustic Night",
      performerName: "Senja Duo",
      joinCode: "KOPI24",
      status: "live",
      acceptingRequests: true,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .set({
        stageId: "stage_1",
        stageHostUid: ALICE_UID,
        requesterUid: BOB_UID,
        requesterName: "Bob",
        songTitle: "Bertaut",
        artistName: "Nadin Amizah",
        status: "queued",
        upvoteCount: 1,
        upvoterUids: [BOB_UID],
        visibility: "live",
        createdAt: now,
        updatedAt: now,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Host creates repertoire song; guest cannot
  await assertSucceeds(
    aliceDb
      .collection("stages")
      .doc("stage_1")
      .collection("repertoire")
      .doc("rep_1")
      .set({
        stageId: "stage_1",
        stageHostUid: ALICE_UID,
        title: "Dan",
        artist: "Sheila On 7",
        genre: "Akustik 90s",
        visibility: "live",
        createdAt: pastDate(5000),
        updatedAt: pastDate(5000),
      })
  );
  await assertFails(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("repertoire")
      .doc("rep_2")
      .set({
        stageId: "stage_1",
        stageHostUid: BOB_UID,
        title: "Hack",
        artist: "Unknown",
        visibility: "live",
        createdAt: pastDate(5000),
        updatedAt: pastDate(5000),
      })
  );
  await assertSucceeds(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("repertoire")
      .where("visibility", "==", "live")
      .get()
  );

  // Host sets request as playing and updates stage nowPlaying fields
  await assertSucceeds(
    aliceDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        status: "playing",
        updatedAt: pastDate(3000),
      })
  );
  await assertSucceeds(
    aliceDb.collection("stages").doc("stage_1").update({
      nowPlayingTitle: "Bertaut",
      nowPlayingArtist: "Nadin Amizah",
      nowPlayingRequester: "Bob",
      updatedAt: pastDate(3000),
    })
  );

  // Host marks as played -> terminal state locked against further updates
  await assertSucceeds(
    aliceDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        status: "played",
        updatedAt: pastDate(1000),
      })
  );
  await assertFails(
    bobDb
      .collection("stages")
      .doc("stage_1")
      .collection("requests")
      .doc("req_bob")
      .update({
        upvoteCount: 2,
        upvoterUids: [BOB_UID, ALICE_UID],
        updatedAt: pastDate(500),
      })
  );
});
