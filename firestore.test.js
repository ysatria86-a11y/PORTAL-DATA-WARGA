const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "rt_pengurus_alice";
const BOB_UID = "other_user_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validHouseholdPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    nomorKk: "3271041205850001",
    kepalaKeluarga: "Hendra Wijaya",
    alamat: "Jl. Pasir Kuda No. 12, RT 02 RW 08",
    nomorRumah: "12",
    statusRumah: "Milik Sendiri",
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validResidentPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    kkId: "kk_01",
    nomorKk: "3271041205850001",
    nomorRumah: "12",
    nik: "3271041508820004",
    namaLengkap: "Hendra Wijaya",
    tempatLahir: "Bogor",
    tanggalLahir: "15-08-1982",
    jenisKelamin: "Laki-laki",
    agama: "Islam",
    statusPerkawinan: "Kawin",
    pekerjaan: "Karyawan Swasta",
    statusDalamKeluarga: "Kepala Keluarga",
    statusTinggal: "Tetap",
    lansia: false,
    balitaPosyandu: false,
    disabilitas: false,
    penerimaBansos: false,
    jenisBansos: "",
    catatanKhusus: "",
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validAnnouncementPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    judul: "Kerja Bakti RT 02 RW 08",
    isi: "Membersihkan saluran air dan lingkungan sekitar.",
    kategori: "Kerja Bakti",
    tanggalAgenda: "Minggu, 29 Nov 2026",
    waktuAgenda: "07.00 - 10.00 WIB",
    lokasi: "Pos Ronda RT 02",
    penanggungJawab: "Seksi Kebersihan",
    pinned: true,
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLetterPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    residentId: "warga_01",
    nomorSurat: "001/RT02-RW08/XI/2026",
    jenisSurat: "Surat Pengantar KTP",
    nik: "3271041508820004",
    nomorKk: "3271041205850001",
    namaWarga: "Hendra Wijaya",
    tempatTanggalLahir: "Bogor, 15-08-1982",
    jenisKelamin: "Laki-laki",
    agama: "Islam",
    statusPerkawinan: "Kawin",
    pekerjaan: "Karyawan Swasta",
    alamat: "Jl. Pasir Kuda No. 12, RT 02 RW 08",
    keperluan: "Pembuatan / Perpanjangan e-KTP di Kelurahan Pasir Kuda",
    isiSurat: "Yang bertanda tangan di bawah ini Pengurus RT 02 RW 08 menerangkan bahwa warga tersebut di atas benar berdomisili di lingkungan RT 02 RW 08 dan mengajukan pengantar KTP ke Kelurahan.",
    wilayahHeader: "RT 02 / RW 08 • KELURAHAN PASIR KUDA • KECAMATAN BOGOR BARAT • KOTA BOGOR",
    tanggalSurat: "23 November 2026",
    modePengajuan: "Pengurus RT",
    statusPersetujuan: "Disetujui Ketua RT",
    disetujuiOleh: "Bpk. Ahmad Fauzi",
    catatanKetuaRt: "",
    kewenanganPenandatangan: "Ketua RT",
    penandatanganNama: "Bpk. Ahmad Fauzi",
    penandatanganJabatan: "Ketua RT 02 RW 08",
    lampiranNama: "ktp_lama.jpg",
    lampiranBase64: "AAAA",
    signedDigital: true,
    signatureCode: "RT02-9A4F-82B1-C3D0",
    qrPayload: "RT02|001/RT02-RW08/XI/2026|3271041508820004|RT02-9A4F-82B1-C3D0",
    signedAtMillis: 1795456000000,
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLetterSettingsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    rtLabel: "RT 02",
    rwLabel: "RW 08",
    kelurahan: "Kelurahan Pasir Kuda",
    kecamatan: "Kecamatan Bogor Barat",
    kota: "Kota Bogor",
    provinsi: "Jawa Barat",
    kodeSuratWilayah: "RT02-RW08",
    namaKetuaRt: "Bpk. Ahmad Fauzi",
    namaSekretarisRt: "Bpk. Rudi Hartono",
    namaWakilKetuaRt: "Bpk. Hendra Wijaya",
    catatanKewenangan: "Surat pengantar tingkat RT sesuai kewenangan pengurus lingkungan setempat.",
    customTemplates: {
      KTP: "Menerangkan bahwa {NAMA} benar warga {RT_RW} {KELURAHAN}.",
      USAHA: "Menerangkan bahwa {NAMA} memiliki usaha di wilayah {RT_RW} {KELURAHAN}.",
    },
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDuesPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    householdId: "kk_01",
    nomorKk: "3271041205850001",
    kepalaKeluarga: "Hendra Wijaya",
    nomorRumah: "12",
    bulanTahun: "2026-11",
    jenisIuran: "Iuran Bulanan",
    nominal: 50000,
    nominalDibayar: 0,
    statusBayar: "Belum Lunas",
    tanggalBayar: "",
    metodeBayar: "",
    verifikasiBendahara: "Belum Diverifikasi",
    verifiedBy: "",
    buktiTransferNama: "",
    buktiTransferBase64: "",
    catatan: "Tagihan bulan November 2026",
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCashTxPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    tipe: "Pengeluaran",
    kategori: "Kebersihan",
    judul: "Pembelian Cairan Fogging & Solar",
    deskripsi: "Untuk kerja bakti fogging blok A sampai blok C.",
    nominal: 185000,
    tanggalTransaksi: "23-11-2026",
    bulanTahun: "2026-11",
    picNama: "Bendahara RT 02",
    terkaitKkId: "",
    terkaitDuesId: "",
    statusPersetujuan: "Menunggu Persetujuan",
    disetujuiOleh: "",
    buktiFotoNama: "nota_fogging.jpg",
    buktiFotoBase64: "AAAA",
    sampleData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDuesConfigPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    tarifBulanan: 50000,
    tarifKeamanan: 25000,
    tarifKebersihan: 20000,
    tarifSosial: 10000,
    tarifKegiatan: 30000,
    jatuhTempoHari: 10,
    namaBankRekening: "BCA 1234567890 a.n. Kas RT 02 RW 08",
    qrisPayloadOrLink: "https://rt02rw08.id/qris",
    namaBendahara: "Ibu Rina Kartika",
    namaKetuaRt: "H. Dede Suryana",
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied read and write on households and residents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/households`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/residents`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").set(validHouseholdPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").set(validResidentPayload(ALICE_UID))
  );
});

test("Owner can list empty user-scoped subcollections and CRUD households + residents", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Listing empty subcollections must succeed
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/households`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/residents`).get());

  // Create household (NO `id` field inside payload)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").set(validHouseholdPayload(ALICE_UID))
  );

  // Partial update household
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").update({
      statusRumah: "Kontrak",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create resident
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").set(validResidentPayload(ALICE_UID))
  );

  // Partial update resident including Klasifikasi Khusus
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").update({
      statusTinggal: "Sementara",
      pekerjaan: "Wiraswasta",
      lansia: true,
      penerimaBansos: true,
      jenisBansos: "PKH",
      catatanKhusus: "Lansia prioritas Posbindu",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Meta preferences CRUD
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/meta`).doc("app").set({
      userId: ALICE_UID,
      seededInitialSample: true,
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Delete resident and household
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").delete());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").set(validHouseholdPayload(ALICE_UID));
    await adminDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").set(validResidentPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/households`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/residents`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/households`).doc("kk_01").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").update({
      namaLengkap: "Disusupi",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/residents`).doc("warga_01").delete());
});

test("Schema validation & immutability: rejects invalid enums, extra @DocumentId id field, future timestamps, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/households`).doc("kk_bad_id").set(
      validHouseholdPayload(ALICE_UID, { id: "kk_bad_id" })
    )
  );

  // Reject invalid statusRumah enum
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/households`).doc("kk_bad_enum").set(
      validHouseholdPayload(ALICE_UID, { statusRumah: "Apartemen" })
    )
  );

  // Reject invalid jenisKelamin / statusTinggal enum
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_bad_enum").set(
      validResidentPayload(ALICE_UID, { statusTinggal: "Turis" })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_future").set(
      validResidentPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid Klasifikasi Khusus field types
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_bad_prio").set(
      validResidentPayload(ALICE_UID, { lansia: "ya" })
    )
  );

  // Create valid doc then reject createdAt mutation on update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_02").set(validResidentPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/residents`).doc("warga_02").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Announcements board: owner CRUD & pin toggle succeed while invalid category or unauth/cross-user access fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/announcements`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/announcements`).doc("info_01").set(validAnnouncementPayload(ALICE_UID))
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/announcements`).get());
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/announcements`).doc("info_01").set(validAnnouncementPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/announcements`).doc("info_01").update({
      pinned: false,
      kategori: "Posyandu",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/announcements`).doc("info_bad").set(
      validAnnouncementPayload(ALICE_UID, { kategori: "Gosip" })
    )
  );

  // Cross-user read/delete rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/announcements`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/announcements`).doc("info_01").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/announcements`).doc("info_01").delete());
});

test("Cover letters & template config: online submission, attachment, Ketua RT approval, 11 types, and QR signing succeed while invalid types or cross-user access fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/letters`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/letterSettings`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/letters`).doc("surat_01").set(validLetterPayload(ALICE_UID))
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/letters`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/letterSettings`).get());

  // Save & update local editable letter templates config
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letterSettings`).doc("config").set(validLetterSettingsPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letterSettings`).doc("config").update({
      kelurahan: "Kelurahan Sukaresmi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create online submission with uploaded requirement document awaiting Ketua RT approval
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_01").set(validLetterPayload(ALICE_UID, {
      jenisSurat: "Surat Keterangan Usaha",
      modePengajuan: "Pengajuan Online Warga",
      statusPersetujuan: "Menunggu Persetujuan",
      disetujuiOleh: "",
      signedDigital: false,
      signatureCode: "",
      qrPayload: "",
      signedAtMillis: 0,
    }))
  );

  // Also allow all new letter types such as Kelahiran, Kematian, Pindah, Belum Menikah, Pengantar Umum
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_kelahiran").set(validLetterPayload(ALICE_UID, {
      jenisSurat: "Surat Keterangan Kelahiran",
    }))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_nikah").set(validLetterPayload(ALICE_UID, {
      jenisSurat: "Surat Keterangan Belum Menikah",
      kewenanganPenandatangan: "Sekretaris RT (a.n. Ketua RT)",
    }))
  );

  // Partial update: Ketua RT approval + digital QR signing
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_01").update({
      statusPersetujuan: "Disetujui Ketua RT",
      disetujuiOleh: "Bpk. Ahmad Fauzi",
      catatanKetuaRt: "Persyaratan KTP/KK lengkap dan valid.",
      signedDigital: true,
      signatureCode: "RT02-ABCD-1234-EF56",
      qrPayload: "RT02|001/RT02-RW08/XI/2026|3271041508820004|RT02-ABCD-1234-EF56",
      signedAtMillis: 1795456050000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid jenisSurat rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_bad").set(
      validLetterPayload(ALICE_UID, { jenisSurat: "Surat Izin Mengemudi" })
    )
  );

  // Invalid approval status rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_bad_status").set(
      validLetterPayload(ALICE_UID, { statusPersetujuan: "Diterbitkan Polri" })
    )
  );

  // Cross-user read/update/delete rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/letters`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/letterSettings`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/letters`).doc("surat_01").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/letters`).doc("surat_01").delete());
});

test("Dues & Cash Book: owner CRUD & receipt attachment succeed while invalid values or unauth/cross-user access fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dues`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cashTransactions`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_01").set(validDuesPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_01").set(validCashTxPayload(ALICE_UID))
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dues`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/duesSettings`).get());

  // Save dues tariff & payment gateway configuration
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/duesSettings`).doc("config").set(validDuesConfigPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/duesSettings`).doc("config").update({
      tarifBulanan: 60000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create dues, record partial payment, then mark paid & verified by Bendahara
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_01").set(validDuesPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_01").update({
      nominalDibayar: 25000,
      statusBayar: "Sebagian",
      tanggalBayar: "23-11-2026",
      metodeBayar: "Transfer Bank",
      verifikasiBendahara: "Menunggu Verifikasi",
      buktiTransferNama: "struk_bca.jpg",
      buktiTransferBase64: "AAAA",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_01").update({
      nominalDibayar: 50000,
      statusBayar: "Lunas",
      verifikasiBendahara: "Terverifikasi Bendahara",
      verifiedBy: "Ibu Rina Kartika",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject bad bulanTahun format and invalid statusBayar
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_bad_month").set(
      validDuesPayload(ALICE_UID, { bulanTahun: "11-2026" })
    )
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_bad_status").set(
      validDuesPayload(ALICE_UID, { statusBayar: "Cicilan" })
    )
  );

  // Create cash transaction with compressed photo proof & Chairman approval
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_01").set(validCashTxPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_01").update({
      nominal: 195000,
      statusPersetujuan: "Disetujui Ketua RT",
      disetujuiOleh: "H. Dede Suryana",
      deskripsi: "Disetujui & diperbarui sesuai struk toko.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject zero nominal & invalid tipe
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_zero").set(
      validCashTxPayload(ALICE_UID, { nominal: 0 })
    )
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_bad_tipe").set(
      validCashTxPayload(ALICE_UID, { tipe: "Pinjaman" })
    )
  );

  // Cross-user isolation checks
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dues`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cashTransactions`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/duesSettings`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_01").delete());

  // Owner cleanup succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dues`).doc("iuran_01").delete());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cashTransactions`).doc("kas_01").delete());
});
