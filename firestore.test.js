const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ctechnumeriquevision@gmail.com";
const ADMIN_UID = "admin_001";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read private collections or write anything", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("news").get());
  await assertFails(unauthDb.collection("contributions").get());
  await assertFails(unauthDb.collection("projects").get());
  await assertFails(unauthDb.collection("documents").get());
});

test("Member onboarding enforces PENDING status and MEMBER role; blocks self-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // Valid member self-registration payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Kouadio",
      prenoms: "Awa",
      telephone: "+2250700000001",
      commune: "Bondoukou",
      sectionId: "sec_centre",
      role: "MEMBER",
      status: "PENDING",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid owner partial update (allowed fields only)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      telephone: "+2250700000009",
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot self-promote role or self-activate status
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );

  // New user cannot create profile directly as ADMIN
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      nom: "Yao",
      prenoms: "Kofi",
      telephone: "+2250700000002",
      commune: "Tanda",
      sectionId: "sec_tanda",
      role: "SECRETARY_GENERAL",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Contributions: members can only submit PENDING; only admin confirms; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const unverifiedAdminDb = testEnv.authenticatedContext("fake_admin", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const ts = pastDate();

  const contribId = `${ALICE_UID}_2026_12`;

  // Member tries to self-confirm -> DENIED
  await assertFails(
    aliceDb.collection("contributions").doc(contribId).set({
      userId: ALICE_UID,
      memberName: "Awa Kouadio",
      sectionId: "sec_centre",
      year: 2026,
      month: 12,
      amountFcfa: 200,
      paymentMethod: "ORANGE_MONEY",
      paymentReference: "OM-12345",
      status: "CONFIRMED",
      paidDateLabel: "26/12/2026",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member submits PENDING -> ALLOWED
  await assertSucceeds(
    aliceDb.collection("contributions").doc(contribId).set({
      userId: ALICE_UID,
      memberName: "Awa Kouadio",
      sectionId: "sec_centre",
      year: 2026,
      month: 12,
      amountFcfa: 200,
      paymentMethod: "ORANGE_MONEY",
      paymentReference: "OM-12345",
      status: "PENDING",
      paidDateLabel: "26/12/2026",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Aligned member query succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("contributions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("contributions").get());

  // Cross-user read denied
  await assertFails(bobDb.collection("contributions").doc(contribId).get());

  // Spoofed unverified admin email denied
  await assertFails(
    unverifiedAdminDb.collection("contributions").doc(contribId).update({
      status: "CONFIRMED",
      receiptCode: "REC-FAKE",
      updatedAt: pastDate(1000),
    })
  );

  // Verified admin confirms -> ALLOWED
  await assertSucceeds(
    adminDb.collection("contributions").doc(contribId).update({
      status: "CONFIRMED",
      confirmedBy: "Trésorier JCB",
      receiptCode: "JCB-REC-2026-01",
      updatedAt: pastDate(1000),
    })
  );
});

test("Projects: only Executive Board and author can read; authorPhone & meeting RDV protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const beUid = "be_vp_001";
  const beDb = testEnv.authenticatedContext(beUid).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  // Seed ACTIVE Executive Board member (Vice-President)
  await assertSucceeds(
    adminDb.collection("users").doc(beUid).set({
      userId: beUid,
      nom: "Diallo",
      prenoms: "Oumar",
      telephone: "+2250700000050",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "VICE_PRESIDENT",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice submits a project request with her phone number
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_req_1").set({
      authorId: ALICE_UID,
      authorName: "Awa Kouadio",
      authorPhone: "0770995601",
      sectionId: "sec_centre",
      title: "Bibliothèque de quartier",
      description: "Création d'un espace de lecture pour les jeunes de Bondoukou.",
      category: "EDUCATION",
      locality: "Bondoukou Centre",
      objectives: "Favoriser la lecture",
      expectedResults: "300 livres disponibles",
      needs: "Étagères et livres",
      status: "SOUMIS",
      progressPercent: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-approve or pre-schedule her own RDV
  await assertFails(
    aliceDb.collection("projects").doc("proj_req_1").update({
      status: "APPROUVE",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("projects").doc("proj_req_1").update({
      meetingDate: "30/12/2026",
      updatedAt: pastDate(1000),
    })
  );

  // Regular member Bob CANNOT read Alice's project request or list all projects
  await assertFails(bobDb.collection("projects").doc("proj_req_1").get());
  await assertFails(bobDb.collection("projects").get());

  // Author Alice CAN query her own project requests
  await assertSucceeds(
    aliceDb.collection("projects").where("authorId", "==", ALICE_UID).get()
  );

  // Executive Board member CAN list all projects, validate, and schedule a rendez-vous
  await assertSucceeds(beDb.collection("projects").get());
  await assertSucceeds(
    beDb.collection("projects").doc("proj_req_1").update({
      status: "APPROUVE",
      progressPercent: 15,
      meetingDate: "05/01/2027",
      meetingTime: "15h00",
      meetingLocation: "Siège social JCB, quartier Zanzan résidentiel",
      meetingNote: "Merci d'apporter le budget estimatif.",
      meetingScheduledBy: "Oumar Diallo (VP)",
      updatedAt: pastDate(1000),
    })
  );

  // Even after approval, regular member Bob still CANNOT read Alice's private request & phone
  await assertFails(bobDb.collection("projects").doc("proj_req_1").get());
});

test("Documents confidentiality and immutable audit_logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("documents").doc("doc_pub").set({
      title: "Statuts officiels JCB",
      category: "STATUTS",
      version: "v2.0",
      dateLabel: "2026",
      summary: "Textes fondateurs de la JCB.",
      accessLevel: "PUBLIC_MEMBER",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("documents").doc("doc_conf").set({
      title: "PV Réunion Bureau",
      category: "COMPTE_RENDU",
      version: "v1.0",
      dateLabel: "Déc 2026",
      summary: "Délibérations confidentielles.",
      accessLevel: "CONFIDENTIAL_BOARD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("documents").where("accessLevel", "==", "PUBLIC_MEMBER").get()
  );
  await assertFails(aliceDb.collection("documents").doc("doc_conf").get());

  // Audit logs immutable even for admin
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      actorId: ADMIN_UID,
      actorName: "Admin JCB",
      action: "VALIDATE_MEMBER",
      targetType: "users",
      targetId: ALICE_UID,
      details: "Adhésion approuvée.",
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.collection("audit_logs").get());
  await assertFails(adminDb.collection("audit_logs").doc("log_1").update({ details: "Tampered" }));
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
});

test("Public stats summary: unauth get allowed, list denied, only verified admin writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  // Admin writes valid aggregate summary
  await assertSucceeds(
    adminDb.collection("public_stats").doc("summary").set({
      sectionsCount: 6,
      projectsCount: 3,
      activitiesCount: 2,
      newsCount: 4,
      activeMembersCount: 12,
      updatedAt: ts,
    })
  );

  // Unauthenticated get on summary succeeds; list & arbitrary doc denied
  await assertSucceeds(unauthDb.collection("public_stats").doc("summary").get());
  await assertFails(unauthDb.collection("public_stats").get());
  await assertFails(unauthDb.collection("public_stats").doc("other").get());

  // Non-admin write denied; delete denied even for admin
  await assertFails(
    aliceDb.collection("public_stats").doc("summary").update({
      projectsCount: 999,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(adminDb.collection("public_stats").doc("summary").delete());
});

test("Public branding config: unauth get allowed, list/non-admin write denied, validates URL", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  // Valid admin branding write with PNG data URL
  await assertSucceeds(
    adminDb.collection("public_config").doc("branding").set({
      logoDataUrl: "data:image/png;base64,iVBORw0KGgo=",
      logoVersion: 1,
      webPortalUrl: "https://jcb-bondoukou.web.app",
      updatedBy: "Admin JCB",
      updatedAt: ts,
    })
  );

  // Unauthenticated get on branding succeeds; list & other doc denied
  await assertSucceeds(unauthDb.collection("public_config").doc("branding").get());
  await assertFails(unauthDb.collection("public_config").get());
  await assertFails(unauthDb.collection("public_config").doc("secrets").get());

  // Non-admin write denied
  await assertFails(
    aliceDb.collection("public_config").doc("branding").update({
      logoVersion: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Invalid URL scheme denied even for admin
  await assertFails(
    adminDb.collection("public_config").doc("branding").set({
      logoDataUrl: "javascript:alert(1)",
      logoVersion: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Delete denied even for admin
  await assertFails(adminDb.collection("public_config").doc("branding").delete());
});

test("Public app_update config: unauth get allowed, non-admin write denied, requires https APK URL", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("public_config").doc("app_update").set({
      versionCode: 2,
      versionName: "1.1.0",
      apkUrl: "https://github.com/ctechnumeriquevision-hub/JCB_Jeunesse-Consciente-Ce-Bondoukou/releases/latest/download/JCB-Bondoukou.apk",
      releaseNotes: "Nouvelle version avec barre d'annonces fixe.",
      mandatory: false,
      updatedBy: "Admin JCB",
      updatedAt: ts,
    })
  );

  await assertSucceeds(unauthDb.collection("public_config").doc("app_update").get());
  await assertFails(aliceDb.collection("public_config").doc("app_update").update({
    versionCode: 99,
    updatedAt: pastDate(1000),
  }));
  await assertFails(adminDb.collection("public_config").doc("app_update").set({
    versionCode: 3,
    versionName: "1.2.0",
    apkUrl: "http://insecure.example.com/app.apk",
    updatedAt: pastDate(1000),
  }));
});

test("Public president_message config: unauth get allowed, non-admin write denied, validates photo & fields", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("public_config").doc("president_message").set({
      title: "Cap sur l'action communautaire à Bondoukou",
      message: "Chers membres, nos réunions officielles se poursuivent avec rigueur et solidarité.",
      signature: "Le Président • JCB Bondoukou",
      photoDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      version: 1,
      updatedBy: "Admin JCB",
      updatedAt: ts,
    })
  );

  await assertSucceeds(unauthDb.collection("public_config").doc("president_message").get());
  await assertFails(aliceDb.collection("public_config").doc("president_message").update({
    title: "Piraté",
    updatedAt: pastDate(1000),
  }));
  await assertFails(adminDb.collection("public_config").doc("president_message").set({
    title: "X",
    message: "OK message valide",
    version: 2,
    updatedAt: pastDate(1000),
  }));
  await assertFails(adminDb.collection("public_config").doc("president_message").set({
    title: "Titre valide",
    message: "Message valide pour test",
    photoDataUrl: "http://insecure.example.com/photo.jpg",
    version: 2,
    updatedAt: pastDate(1000),
  }));
  await assertFails(adminDb.collection("public_config").doc("president_message").delete());
});

test("Public editable site banners: unauth get allowed, non-admin write denied, validates photo URLs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  for (const docId of ["hero_banner", "identity_banner", "projects_banner"]) {
    await assertSucceeds(
      adminDb.collection("public_config").doc(docId).set({
        eyebrow: "Séminaire 2026",
        title: `Titre personnalisé ${docId}`,
        subtitle: "Photo réelle du séminaire annuel de Bondoukou.",
        photoDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
        version: 1,
        updatedBy: "Admin JCB",
        updatedAt: ts,
      })
    );
    await assertSucceeds(unauthDb.collection("public_config").doc(docId).get());
    await assertFails(aliceDb.collection("public_config").doc(docId).update({
      title: "Piraté",
      updatedAt: pastDate(1000),
    }));
    await assertFails(adminDb.collection("public_config").doc(docId).set({
      title: "Titre valide",
      photoDataUrl: "http://insecure.example.com/photo.jpg",
      version: 2,
      updatedAt: pastDate(1000),
    }));
    await assertFails(adminDb.collection("public_config").doc(docId).delete());
  }
});

test("Official JCB governance roles: admin assigns valid roles; invalid roles rejected", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  for (const role of [
    "VICE_PRESIDENT",
    "DEPUTY_SECRETARY_GENERAL",
    "DEPUTY_TREASURER",
    "CONTROL_COMMITTEE",
    "STATUTORY_AUDITOR",
    "ADVISOR",
  ]) {
    await assertSucceeds(
      adminDb.collection("users").doc(`user_${role.toLowerCase()}`).set({
        userId: `user_${role.toLowerCase()}`,
        nom: "Ouattara",
        prenoms: "Test",
        telephone: "+2250700000099",
        commune: "Bondoukou",
        sectionId: "sec_bdk_centre",
        role,
        status: "ACTIVE",
        consentAccepted: true,
        notificationsEnabled: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  await assertFails(
    adminDb.collection("users").doc("user_invalid_role").set({
      userId: "user_invalid_role",
      nom: "Ouattara",
      prenoms: "Invalid",
      telephone: "+2250700000099",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "UNKNOWN_ROLE",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("News moderation: comm officer submits PENDING only; SG flags/rejects/publishes; public reads PUBLISHED only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const commUid = "comm_001";
  const sgUid = "sg_001";
  const commDb = testEnv.authenticatedContext(commUid).firestore();
  const sgDb = testEnv.authenticatedContext(sgUid).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastDate();

  // Seed ACTIVE communication officer and ACTIVE secretary general
  await assertSucceeds(
    adminDb.collection("users").doc(commUid).set({
      userId: commUid,
      nom: "Kone",
      prenoms: "Mariam",
      telephone: "+2250700000010",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "COMMUNICATION_OFFICER",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(sgUid).set({
      userId: sgUid,
      nom: "Bamba",
      prenoms: "Issa",
      telephone: "+2250700000011",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "SECRETARY_GENERAL",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Comm officer CANNOT publish directly as PUBLISHED or pinned
  await assertFails(
    commDb.collection("news").doc("news_bad").set({
      title: "Annonce directe interdite",
      summary: "Tentative de publication sans validation SG.",
      content: "Contenu complet d'une annonce non validée.",
      category: "ANNONCE",
      authorName: "Mariam Kone",
      authorId: commUid,
      status: "PUBLISHED",
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Comm officer submits PENDING with valid image data URL -> ALLOWED
  await assertSucceeds(
    commDb.collection("news").doc("news_comm_1").set({
      title: "Grande journée citoyenne à Zanzan",
      summary: "Mobilisation des jeunes de Bondoukou ce samedi.",
      content: "Rendez-vous dès 08h00 au siège social quartier Zanzan résidentiel.",
      category: "ANNONCE",
      authorName: "Mariam Kone",
      authorId: commUid,
      authorRole: "COMMUNICATION_OFFICER",
      imageDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      status: "PENDING",
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unauthenticated cannot read PENDING news
  await assertFails(unauthDb.collection("news").doc("news_comm_1").get());

  // SG flags the announcement -> ALLOWED
  await assertSucceeds(
    sgDb.collection("news").doc("news_comm_1").update({
      status: "FLAGGED",
      reviewedBy: "Issa Bamba (SG)",
      reviewNote: "Merci de préciser l'heure de fin.",
      updatedAt: pastDate(1000),
    })
  );

  // Comm officer resubmits as PENDING -> ALLOWED
  await assertSucceeds(
    commDb.collection("news").doc("news_comm_1").update({
      content: "Rendez-vous de 08h00 à 12h00 au siège social quartier Zanzan résidentiel.",
      status: "PENDING",
      updatedAt: pastDate(500),
    })
  );

  // SG accepts & publishes -> ALLOWED, now unauth query for PUBLISHED succeeds
  await assertSucceeds(
    sgDb.collection("news").doc("news_comm_1").update({
      status: "PUBLISHED",
      reviewedBy: "Issa Bamba (SG)",
      pinned: true,
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    unauthDb.collection("news").where("status", "==", "PUBLISHED").get()
  );

  // SG can edit a PUBLISHED announcement directly (stays PUBLISHED)
  await assertSucceeds(
    sgDb.collection("news").doc("news_comm_1").update({
      title: "Grande journée citoyenne à Zanzan (Mise à jour)",
      content: "Rendez-vous de 08h00 à 12h30 au siège social quartier Zanzan résidentiel.",
      updatedAt: pastDate(80),
    })
  );

  // Comm officer can edit their own PUBLISHED announcement, sending it back to PENDING
  await assertFails(
    commDb.collection("news").doc("news_comm_1").update({
      title: "Modif directe non validée",
      status: "PUBLISHED",
      updatedAt: pastDate(70),
    })
  );
  await assertSucceeds(
    commDb.collection("news").doc("news_comm_1").update({
      title: "Grande journée citoyenne à Zanzan (Corrigée)",
      status: "PENDING",
      pinned: false,
      updatedAt: pastDate(60),
    })
  );

  // Comm officer cannot delete
  await assertFails(commDb.collection("news").doc("news_comm_1").delete());

  // SG can reject or delete
  await assertSucceeds(
    sgDb.collection("news").doc("news_comm_1").update({
      status: "REJECTED",
      reviewNote: "Doublon.",
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(sgDb.collection("news").doc("news_comm_1").delete());
});

test("Secretary General creates sections, assigns member roles & sections, logs audit, and cannot escalate to SUPER_ADMIN", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const sgUid = "sg_sections_01";
  const memberUid = "member_sections_01";
  const superAdminUid = "super_sections_01";
  const sgDb = testEnv.authenticatedContext(sgUid).firestore();
  const memberDb = testEnv.authenticatedContext(memberUid).firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("users").doc(sgUid).set({
      userId: sgUid,
      nom: "Bamba",
      prenoms: "Issa",
      telephone: "+2250700000021",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "SECRETARY_GENERAL",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(memberUid).set({
      userId: memberUid,
      nom: "Kouakou",
      prenoms: "Awa",
      telephone: "+2250700000022",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "MEMBER",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(superAdminUid).set({
      userId: superAdminUid,
      nom: "Admin",
      prenoms: "Super",
      telephone: "+2250700000023",
      commune: "Bondoukou",
      sectionId: "sec_bdk_centre",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      consentAccepted: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular member cannot create sections
  await assertFails(
    memberDb.collection("sections").doc("sec_unauthorized").set({
      name: "Section Piratée",
      code: "SEC-BAD",
      commune: "Bondoukou",
      description: "Non autorisé",
      leaderName: "Awa",
      leaderRole: "Membre",
      memberCount: 0,
      meetingSchedule: "Samedi 10h",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // SG creates and updates a section -> ALLOWED
  await assertSucceeds(
    sgDb.collection("sections").doc("sec_zanzan_nord").set({
      name: "Section Zanzan Nord",
      code: "SEC-ZNZN",
      commune: "Bondoukou",
      description: "Mobilisation jeunesse quartier Zanzan Nord.",
      leaderName: "Awa Kouakou",
      leaderRole: "Responsable de section",
      memberCount: 1,
      meetingSchedule: "Dimanche 16h00",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    sgDb.collection("sections").doc("sec_zanzan_nord").update({
      meetingSchedule: "Samedi 16h30",
      updatedAt: pastDate(500),
    })
  );

  // SG assigns member to the new section and promotes to SECTION_LEADER -> ALLOWED
  await assertSucceeds(
    sgDb.collection("users").doc(memberUid).update({
      sectionId: "sec_zanzan_nord",
      role: "SECTION_LEADER",
      fonction: "Responsable Zanzan Nord",
      updatedAt: pastDate(400),
    })
  );

  // SG writes audit log & notification & updates public_stats -> ALLOWED
  await assertSucceeds(
    sgDb.collection("notifications").doc("notif_sec_01").set({
      title: "Affectation de section",
      message: "Vous êtes affectée à la Section Zanzan Nord.",
      type: "ADHESION",
      targetUserId: memberUid,
      createdAt: pastDate(300),
    })
  );
  await assertSucceeds(
    sgDb.collection("audit_logs").doc("audit_sec_01").set({
      actorId: sgUid,
      actorName: "Issa Bamba",
      action: "SECTION_CREATE",
      targetType: "section",
      targetId: "sec_zanzan_nord",
      details: "Création de la section Zanzan Nord",
      createdAt: pastDate(300),
    })
  );
  await assertSucceeds(
    sgDb.collection("public_stats").doc("summary").set({
      sectionsCount: 4,
      projectsCount: 2,
      activitiesCount: 3,
      newsCount: 3,
      activeMembersCount: 15,
      updatedAt: pastDate(200),
    })
  );

  // SG CANNOT escalate a member to SUPER_ADMIN or edit an existing SUPER_ADMIN
  await assertFails(
    sgDb.collection("users").doc(memberUid).update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    sgDb.collection("users").doc(superAdminUid).update({
      status: "SUSPENDED",
      updatedAt: pastDate(100),
    })
  );
});

