const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_player_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validQuizPayload(ownerId, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    ownerId,
    authorName: "Alisher",
    shareCode: "K7M9P2",
    type: "QUIZ",
    title: "Matematika Viktorinasi",
    description: "Tezkor savol-javob o'yini",
    themeKey: "COBALT",
    publicVisible: true,
    playCount: 0,
    coverEmoji: "🎯",
    quizQuestions: [
      {
        prompt: "2 + 2 nechiga teng?",
        options: ["3", "4", "5", "6"],
        correctIndex: 1,
        explanation: "To'g'ri javob 4.",
      },
    ],
    quizTimerSeconds: 20,
    quizShuffle: false,
    quizPointsPerCorrect: 10,
    shopCurrency: "so'm",
    shopContact: "",
    shopButtonLabel: "Buyurtma berish",
    shopProducts: [],
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("projects").where("publicVisible", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("projects").doc("proj_1").set(validQuizPayload(ALICE_UID))
  );
});

test("Owner can create, partially update, and delete project; rejects id field & bad timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_1").set(validQuizPayload(ALICE_UID))
  );

  // Partial update preserves createdAt and ownerId
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_1").update({
      title: "Yangilangan Viktorina",
      publicVisible: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id' field on create
  await assertFails(
    aliceDb
      .collection("projects")
      .doc("proj_2")
      .set(validQuizPayload(ALICE_UID, { id: "proj_2" }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("projects")
      .doc("proj_3")
      .set(
        validQuizPayload(ALICE_UID, {
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Reject owner spoofing playCount on update
  await assertFails(
    aliceDb.collection("projects").doc("proj_1").update({
      playCount: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can delete
  await assertSucceeds(aliceDb.collection("projects").doc("proj_1").delete());
});

test("Cross-user isolation: Bob can read public project and increment playCount by +1 only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("projects").doc("pub_1").set(validQuizPayload(ALICE_UID));
    await db
      .collection("projects")
      .doc("priv_1")
      .set(validQuizPayload(ALICE_UID, { publicVisible: false, shareCode: "A1B2C3" }));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob CAN read public and query public
  await assertSucceeds(bobDb.collection("projects").doc("pub_1").get());
  await assertSucceeds(
    bobDb.collection("projects").where("publicVisible", "==", true).get()
  );
  await assertSucceeds(
    bobDb
      .collection("projects")
      .where("shareCode", "==", "K7M9P2")
      .where("publicVisible", "==", true)
      .limit(1)
      .get()
  );

  // Bob CANNOT read private project or run unfiltered list query
  await assertFails(bobDb.collection("projects").doc("priv_1").get());
  await assertFails(bobDb.collection("projects").get());

  // Bob CAN increment playCount by exactly +1 on public project
  await assertSucceeds(
    bobDb.collection("projects").doc("pub_1").update({ playCount: 1 })
  );

  // Bob CANNOT increment by +2, edit title, or delete
  await assertFails(
    bobDb.collection("projects").doc("pub_1").update({ playCount: 5 })
  );
  await assertFails(
    bobDb.collection("projects").doc("pub_1").update({ title: "Hacked" })
  );
  await assertFails(bobDb.collection("projects").doc("pub_1").delete());
});

test("Owner queries own projects including private drafts", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("projects")
      .doc("draft_1")
      .set(validQuizPayload(ALICE_UID, { publicVisible: false }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("projects").where("ownerId", "==", ALICE_UID).get()
  );
});

test("Validation rejects bad shareCode, invalid theme, and spoofed ownerId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("projects")
      .doc("bad_1")
      .set(validQuizPayload(BOB_UID))
  );
  await assertFails(
    aliceDb
      .collection("projects")
      .doc("bad_2")
      .set(validQuizPayload(ALICE_UID, { shareCode: "lower!" }))
  );
  await assertFails(
    aliceDb
      .collection("projects")
      .doc("bad_3")
      .set(validQuizPayload(ALICE_UID, { themeKey: "NEON_PINK" }))
  );
});
