const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_lash_01";
const BOB_UID = "bob_lash_02";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("services").doc("svc_1").set({
      userId: ALICE_UID,
      name: "Volume Brasileiro",
      category: "APLICACAO",
      durationMinutes: 120,
      priceCents: 18000,
      maintenanceDays: 21,
      depositRequired: true,
      active: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's studio, clients, or appointments", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studioName: "Studio Alice Lash",
      designerName: "Alice Silva",
      bookingSlug: "studio-alice-lash",
      monthlyGoalCents: 800000,
      depositPercent: 30,
      cancellationHours: 24,
      autoConfirmOnline: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(ALICE_UID).collection("clients").doc("cli_1").set({
      userId: ALICE_UID,
      fullName: "Mariana Costa",
      phone: "11999998888",
      anamnesisSigned: true,
      loyaltyStamps: 3,
      lastVisitEpochMs: 1700000000000,
      nextMaintenanceEpochMs: 1701800000000,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("clients").doc("cli_1").update({
      fullName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update StudioProfile, rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studioName: "Atelier Lumière Lash",
      designerName: "Camila Souza",
      bookingSlug: "atelier-lumiere",
      bio: "Especialista em Volume Brasileiro e Visagismo",
      city: "São Paulo - SP",
      whatsappNumber: "11988887777",
      instagramHandle: "@atelierlumiere.lash",
      monthlyGoalCents: 1000000,
      depositPercent: 30,
      cancellationHours: 24,
      autoConfirmOnline: false,
      workHoursSummary: "Seg–Sáb • 09h às 19h",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update succeeds (including company logoBase64 and Google Calendar sync flag)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyGoalCents: 1200000,
      logoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      googleCalendarSyncEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      studioName: "Future Studio",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Owner can manage LashServices, LashClients, LashAppointments, Transactions, and Supplies", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Service
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("services").doc("svc_1").set({
      userId: ALICE_UID,
      name: "Volume Brasileiro",
      category: "APLICACAO",
      description: "Fios em Y com efeito natural e retenção prolongada",
      durationMinutes: 120,
      priceCents: 18000,
      maintenanceDays: 21,
      depositRequired: true,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Rejects @DocumentId 'id' inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("services").doc("svc_bad").set({
      id: "svc_bad",
      userId: ALICE_UID,
      name: "Volume Russo",
      category: "APLICACAO",
      durationMinutes: 150,
      priceCents: 22000,
      maintenanceDays: 21,
      depositRequired: true,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Client
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("clients").doc("cli_1").set({
      userId: ALICE_UID,
      fullName: "Juliana Mendes",
      phone: "11991234567",
      birthDate: "12/04",
      eyeShape: "Amendoados",
      mappingStyle: "Gatinho",
      curvature: "CC",
      thickness: "0.07",
      sizesPattern: "8-9-10-11-12-11",
      adhesiveUsed: "Elite HS-10",
      allergyNotes: "Sem alergias conhecidas",
      anamnesisSigned: true,
      loyaltyStamps: 2,
      lastVisitEpochMs: 1700000000000,
      nextMaintenanceEpochMs: 1701800000000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Appointment create -> confirm -> complete (terminal lock test)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("apt_1").set({
      userId: ALICE_UID,
      clientId: "cli_1",
      clientName: "Juliana Mendes",
      clientPhone: "11991234567",
      serviceId: "svc_1",
      serviceName: "Volume Brasileiro",
      dateKey: "2026-12-10",
      startTime: "14:00",
      durationMinutes: 120,
      priceCents: 18000,
      depositCents: 5400,
      depositPaid: true,
      status: "PENDENTE",
      source: "LINK_ONLINE",
      mappingSnapshot: "Gatinho CC 0.07 (8-12mm)",
      notes: "Primeira aplicação",
      reminderSent: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("apt_1").update({
      status: "CONCLUIDO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal appointment cannot change status back to PENDENTE
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("apt_1").update({
      status: "PENDENTE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal appointment CAN update notes and googleCalendarEventId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("apt_1").update({
      notes: "Retenção ótima, retorno em 21 dias",
      googleCalendarEventId: "gcal_evt_12345",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "Volume Brasileiro - Juliana",
      type: "RECEITA",
      category: "Atendimento",
      paymentMethod: "PIX",
      amountCents: 18000,
      dateKey: "2026-12-10",
      appointmentId: "apt_1",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Supply
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supplies").doc("sup_1").set({
      userId: ALICE_UID,
      name: "Adesivo Elite HS-10",
      brand: "Sobelle",
      category: "Adesivo/Cola",
      quantity: 2,
      minQuantity: 1,
      unitLabel: "frasco 3ml",
      openedDateKey: "2026-11-25",
      createdAt: past,
      updatedAt: past,
    })
  );

  // List queries succeed on subcollections
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("services").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("clients").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("supplies").get());

  // Mapping record create, invalid rating rejection, and cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mappings").doc("map_1").set({
      userId: ALICE_UID,
      clientId: "cli_1",
      clientName: "Juliana Mendes",
      dateKey: "2026-12-10",
      technique: "Volume Brasileiro",
      mappingStyle: "Gatinho",
      curvature: "CC",
      thickness: "0.07",
      sectorSizes: "8-9-10-11-12-11",
      spikesPattern: "",
      adhesiveUsed: "Elite HS-10",
      retentionRating: 5,
      notes: "Ótima simetria",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mappings").doc("map_bad").set({
      userId: ALICE_UID,
      clientId: "cli_1",
      clientName: "Juliana Mendes",
      dateKey: "2026-12-10",
      technique: "Volume Brasileiro",
      mappingStyle: "Gatinho",
      curvature: "CC",
      thickness: "0.07",
      sectorSizes: "8-9-10-11-12-11",
      retentionRating: 99,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mappings").get());

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mappings").get());
});
