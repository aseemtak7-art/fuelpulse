/* FuelPulse Official Website configuration & interactivity */

// Update apkUrl whenever you release a new version or host the APK directly
// (e.g., "./FuelPulse-v2.7.0.apk", a GitHub Releases link, or a public Google Drive link).
const DOWNLOAD_CONFIG = {
  apkUrl: "https://github.com/aseemtak7-art/fuelpulse/releases/download/v2.7.0/FuelPulse-v2.7.0.apk",
  releasesApiUrl: "https://api.github.com/repos/aseemtak7-art/fuelpulse/releases",
  sha256: "048b780c0a6f572552a009b87908a54a481ebb440d38710e46dd6d610cdd5915",
  version: "v2.7.0"
};

const TRANSLATIONS = {
  en: {
    nav_features: "Features",
    nav_calc: "Calculator",
    nav_vehicles: "Vehicles",
    nav_install: "Install Guide",
    nav_faq: "FAQ",
    nav_download: "Download APK",
    hero_eyebrow: "ANDROID APP · v2.7.0 · 100% OFFLINE",
    hero_title: "Know your exact mileage. Refuel on the right day.",
    hero_subtitle: "FuelPulse tracks real full-to-full mileage (km/L), auto-calculates liters from rupees (₹), alerts by remaining km, syncs odometer live over GPS, and runs 100% offline — no login, no ads.",
    hero_btn_dl: "Download APK (20 MB)",
    hero_btn_guide: "How to Install",
    meta_ver: "Version",
    meta_android: "Android",
    meta_storage: "Storage",
    meta_storage_val: "Local Room DB",
    feat_eyebrow: "BUILT FOR DAILY RIDERS",
    feat_title: "Everything you need for bike & scooter fuel care",
    feat_desc: "Designed around quick pump entries, clear INR (₹) numbers, and automatic warnings that work even when your phone restarts.",
    f1_t: "Auto ₹ → Liter Calculator",
    f1_d: "Type ₹150 or tap quick ₹ chips in Add Fuel and FuelPulse instantly calculates exact liters using your saved petrol rate — plus full-to-full km/L mileage.",
    f2_t: "KM-Based Refuel Alert",
    f2_d: "Set your warning by remaining km (default 10 km) and vehicle average (km/L) inside Garage. Alerts trigger right when range hits your km threshold.",
    f3_t: "Next Service Due Tracker",
    f3_d: "Visual dual progress bars track service countdown in both kilometers and days. Log a fresh service with cost and notes to reset the cycle automatically.",
    f4_t: "Live Auto GPS Odometer",
    f4_d: "Set your odometer once — anti-drift GPS ignores indoor jitter, auto-starts at ≥5 km/h with 25m real movement, and updates your odometer live every 50m.",
    f5_t: "Multi-Vehicle Garage",
    f5_d: "Manage bikes, scooters, and cars from one switcher. Each vehicle keeps its own tank size, km alert threshold, average mileage, logs, and service schedule.",
    f6_t: "Offline CSV Export & Hinglish",
    f6_d: "Export your entire fill-up log as CSV anytime. Switch smoothly between Hinglish and English alerts and screens inside Garage settings.",
    calc_eyebrow: "LIVE PREVIEW",
    calc_title: "Try the FuelPulse mileage & refuel estimator",
    calc_desc: "Test the same core logic FuelPulse runs offline on your phone — adjust liters, odometer gap, and daily riding distance to see your predicted refuel day.",
    calc_note: "This preview runs locally in your browser. Install the Android app to save logs, track service dates, and receive phone alerts.",
    c_dist: "Distance since last full tank (km)",
    c_liters: "Fuel filled (liters)",
    c_price: "Petrol price (₹ / liter)",
    c_tank: "Tank capacity (liters)",
    c_reserve: "Reserve warning (liters)",
    c_daily: "Daily riding (km / day)",
    r_mileage: "Avg Mileage",
    r_costkm: "Cost per km",
    r_usable: "Usable Range",
    r_days: "Next Refuel Alert",
    veh_eyebrow: "CUSTOMIZABLE PROFILES",
    veh_title: "Generic starter profiles for any vehicle",
    veh_desc: "Start with Scooter, Bike, or Car defaults and rename or edit tank size, km warning threshold, average (km/L), and service interval anytime.",
    th_model: "Starter Profile",
    th_type: "Type",
    th_service: "Default Service",
    th_tank: "Default Tank",
    th_reserve: "Warn At",
    dl_eyebrow: "OFFICIAL ANDROID BUILD",
    dl_title: "Download FuelPulse v2.7.0",
    dl_desc: "Direct APK download for Android phones. Includes auto ₹→Liter calculator, km-based alerts, live GPS odometer sync, and anti-drift fix.",
    dl_btn: "Download FuelPulse-v2.7.0.apk",
    dl_copy_link: "Copy Download Link",
    dl_access_note: "Direct download — verify file integrity anytime using the SHA-256 checksum.",
    spec_file: "File name",
    spec_pkg: "Package",
    spec_ver: "Version",
    spec_size: "APK size",
    spec_sdk: "Compatibility",
    spec_dev: "Developer",
    meta_downloads: "Downloads",
    spec_total_dl: "Total downloads",
    spec_latest_dl: "v2.7.0 downloads",
    copy: "Copy",
    inst_eyebrow: "SETUP IN 60 SECONDS",
    inst_title: "How to install FuelPulse APK",
    inst_desc: "Because FuelPulse is distributed directly outside the Play Store, Android will show one quick confirmation prompt.",
    s1_t: "Download the APK",
    s1_d: "Tap the Download APK button above and wait for FuelPulse-v2.7.0.apk (20 MB) to finish saving on your phone.",
    s2_t: "Allow Unknown Apps",
    s2_d: "Open the downloaded file. If prompted, tap Settings and turn on Allow from this source for your browser or Files app.",
    s3_t: "Install & Start Offline",
    s3_d: "Tap Install, open FuelPulse, select your bike or scooter (or add a custom one), and log your first fill-up.",
    priv_eyebrow: "PRIVACY FIRST",
    priv_title: "Your fuel data stays on your phone",
    priv_desc: "FuelPulse has no account login, no remote server, and no third-party ad SDKs. Every fill-up, service record, and GPS ride lives inside your local Room SQLite database.",
    p1_t: "Notifications",
    p1_d: "Used only to send your scheduled refuel-day reminder and optional test alerts.",
    p2_t: "Boot Completed",
    p2_d: "Reschedules your refuel alarm automatically after your phone restarts.",
    p3_t: "Location (Optional)",
    p3_d: "Requested only if you turn on Auto-Ride GPS tracking. FuelPulse works completely without it.",
    faq_eyebrow: "COMMON QUESTIONS",
    faq_title: "Frequently asked questions",
    q1: "Is FuelPulse completely free and offline?",
    a1: "Yes. FuelPulse is free to use, requires no login, and stores all records locally on your device using Room SQLite.",
    q2: "How accurate is the mileage (km/L) calculation?",
    a2: "FuelPulse computes exact full-to-full tank mileage between consecutive full fill-ups. Partial fill-ups are accumulated into the next full refill for accurate averages.",
    q3: "Why does Android show a warning when installing an APK?",
    a3: "Android shows a standard security prompt for any app installed outside Google Play. You can verify the downloaded file matches the SHA-256 checksum listed above.",
    q4: "Do I have to keep GPS on to use FuelPulse?",
    a4: "No. GPS Auto-Ride is completely optional. You can track mileage, refuel alerts, and service intervals manually by updating your odometer and fuel logs.",
    q5: "Will updating to a newer APK erase my logs?",
    a5: "Updating normally from v2.0.0–v2.6.x keeps your existing Room database intact (safe v1→v2 migration). Uninstalling first deletes local records, so export CSV if needed.",
    footer_copy: "© 2026 Aseem Tak · Offline mileage, refuel warning & service tracker for Android.",
    footer_privacy: "Privacy"
  },
  hi: {
    nav_features: "Features",
    nav_calc: "Calculator",
    nav_vehicles: "Gaadiyan",
    nav_install: "Kaise Install Karein",
    nav_faq: "FAQ",
    nav_download: "APK Download",
    hero_eyebrow: "ANDROID APP · v2.7.0 · 100% OFFLINE",
    hero_title: "Asli mileage jaano. Sahi din petrol bharwao.",
    hero_subtitle: "FuelPulse real mileage (km/L) nikalta hai, ₹ daalne par khud liter calculate karta hai, bache hue km par alert deta hai, GPS se live odometer badhata hai — bina login, bina ads.",
    hero_btn_dl: "APK Download (20 MB)",
    hero_btn_guide: "Install Guide",
    meta_ver: "Version",
    meta_android: "Android",
    meta_storage: "Data Storage",
    meta_storage_val: "Local Room DB",
    feat_eyebrow: "DAILY RIDERS KE LIYE",
    feat_title: "Bike aur scooter fuel care ke liye sab kuch ek app mein",
    feat_desc: "Pump par fast entry, seedha INR (₹) hisaab, aur phone restart ke baad bhi active rehne wala petrol warning alert.",
    f1_t: "Auto ₹ → Liter Calculator",
    f1_d: "Add Fuel mein bas ₹150 likho ya quick chip dabao — aapke petrol rate ke hisaab se app khud exact liters nikal dega.",
    f2_t: "KM-Based Petrol Alert",
    f2_d: "Garage mein 'Warn at (km)' (default 10 km) aur apna average (km/L) set karo. Bachi range threshold par aate hi alert mil jayega.",
    f3_t: "Next Service Due Tracker",
    f3_d: "Visual progress bars km aur din dono mein service countdown dikhati hain. Nayi service log karte hi countdown reset ho jata hai.",
    f4_t: "Live Auto GPS Odometer",
    f4_d: "Ek baar odometer set karo — anti-drift GPS baithe rehne ka drift ignore karta hai aur ≥5 km/h + 25m chalne par har 50m mein odometer live badhata hai.",
    f5_t: "Multi-Vehicle Garage",
    f5_d: "Ek hi app mein bikes, scooters aur cars add karo. Har gaadi ka tank size, km alert, average (km/L), logs aur service schedule alag rehta hai.",
    f6_t: "CSV Export & Hinglish",
    f6_d: "Poora petrol record kabhi bhi CSV mein export karo. Garage settings se Hinglish ya English toggle karo.",
    calc_eyebrow: "LIVE DEMO",
    calc_title: "FuelPulse mileage aur refuel day calculator try karo",
    calc_desc: "Wahi formula browser mein test karo jo FuelPulse app offline chalata hai — km, liters aur daily ride badal ke dekho.",
    calc_note: "Ye demo sirf browser mein chalta hai. Record save karne, service track karne aur alert pane ke liye Android APK install karo.",
    c_dist: "Pichli full tank se kitne km chale (km)",
    c_liters: "Kitna petrol bharwaya (liters)",
    c_price: "Petrol rate (₹ / liter)",
    c_tank: "Tank capacity (liters)",
    c_reserve: "Reserve warning (liters)",
    c_daily: "Roj kitne km chalate ho (km/day)",
    r_mileage: "Avg Mileage",
    r_costkm: "Per km kharcha",
    r_usable: "Reserve se pehle km",
    r_days: "Agla Petrol Alert",
    veh_eyebrow: "CUSTOMIZABLE PROFILES",
    veh_title: "Har gaadi ke liye simple starter profiles",
    veh_desc: "Scooter, Bike ya Car profile se shuru karo — aur apni gaadi ka naam, tank size, km alert, average aur service interval kabhi bhi badlo.",
    th_model: "Starter Profile",
    th_type: "Type",
    th_service: "Default Service",
    th_tank: "Default Tank",
    th_reserve: "Warn At",
    dl_eyebrow: "OFFICIAL ANDROID BUILD",
    dl_title: "FuelPulse v2.7.0 Download Karo",
    dl_desc: "Direct APK download Android phones ke liye. Auto ₹→Liter, km-based alerts, live GPS odometer sync, aur anti-drift fix ke saath.",
    dl_btn: "FuelPulse-v2.7.0.apk Download",
    dl_copy_link: "Download Link Copy Karo",
    dl_access_note: "Direct download — file sahi hai ya nahi, SHA-256 checksum se verify kar sakte ho.",
    spec_file: "File naam",
    spec_pkg: "Package",
    spec_ver: "Version",
    spec_size: "APK size",
    spec_sdk: "Support",
    spec_dev: "Developer",
    meta_downloads: "Downloads",
    spec_total_dl: "Kul downloads",
    spec_latest_dl: "v2.7.0 downloads",
    copy: "Copy",
    inst_eyebrow: "60 SECOND SETUP",
    inst_title: "FuelPulse APK kaise install karein",
    inst_desc: "Kyunki ye app Play Store ke bahar se direct APK ke roop mein download hota hai, Android ek baar permission maangega.",
    s1_t: "APK download karo",
    s1_d: "Upar diye Download button par tap karo aur FuelPulse-v2.7.0.apk (20 MB) phone mein save hone do.",
    s2_t: "Unknown Apps allow karo",
    s2_d: "Downloaded file kholo. Agar prompt aaye to Settings mein jaakar 'Allow from this source' ON kar do.",
    s3_t: "Install karke shuru karo",
    s3_d: "Install par tap karo, app kholo, apni gaadi select karo aur pehla petrol entry daal do.",
    priv_eyebrow: "PRIVACY FIRST",
    priv_title: "Aapka data sirf aapke phone mein rehta hai",
    priv_desc: "FuelPulse mein koi login, server ya ads nahi hain. Har entry local Room SQLite database mein safe rehti hai.",
    p1_t: "Notifications",
    p1_d: "Sirf petrol bharwane ke din reminder aur test warning bhejne ke liye.",
    p2_t: "Boot Completed",
    p2_d: "Phone restart hone ke baad refuel alarm apne aap wapas set karne ke liye.",
    p3_t: "Location (Optional)",
    p3_d: "Sirf tab maangta hai jab aap Auto-Ride GPS ON karte ho. Iske bina bhi app poora chalta hai.",
    faq_eyebrow: "COMMON SAWAAL",
    faq_title: "Aksar pooche jaane wale sawaal",
    q1: "Kya FuelPulse bilkul free aur offline hai?",
    a1: "Haan. Koi charge nahi, koi login nahi — poora data aapke phone ke Room SQLite database mein save hota hai.",
    q2: "Mileage (km/L) kitna accurate aata hai?",
    a2: "Consecutive full-tank entries ke beech exact mileage nikalta hai. Beech ke partial fill-ups agli full entry mein auto-count ho jaate hain.",
    q3: "APK install karte time Android warning kyun dikhata hai?",
    a3: "Play Store ke bahar se koi bhi APK install karne par Android ye normal security message dikhata hai. Upar diye SHA-256 se file verify ki ja sakti hai.",
    q4: "Kya GPS hamesha ON rakhna padta hai?",
    a4: "Bilkul nahi. GPS Auto-Ride optional hai. Bina GPS ke bhi meter reading aur petrol logs se poora app chalta hai.",
    q5: "Naya APK update karne par purana data delete hoga kya?",
    a5: "v2.0.0–v2.6.x se direct update karne par Room data safe rehta hai (safe v1→v2 migration). Uninstall karke reinstall karne se local data delete hota hai, isliye pehle CSV export kar lo.",
    footer_copy: "© 2026 Aseem Tak · Android ke liye offline mileage, petrol alert aur service tracker.",
    footer_privacy: "Privacy"
  }
};

let currentLang = "en";
let toastTimer = null;

function showToast(msg) {
  const toast = document.getElementById("toast");
  if (!toast) return;
  toast.textContent = msg;
  toast.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toast.hidden = true;
  }, 2400);
}

function applyLanguage(lang) {
  currentLang = lang;
  const dict = TRANSLATIONS[lang] || TRANSLATIONS.en;
  document.documentElement.lang = lang === "hi" ? "hi-Latn" : "en";
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    if (dict[key]) {
      el.textContent = dict[key];
    }
  });
  const langLabel = document.getElementById("lang-label");
  if (langLabel) {
    langLabel.textContent = lang === "en" ? "Hinglish" : "English";
  }
  updateCalculator();
}

function updateCalculator() {
  const dist = parseFloat(document.getElementById("calc-dist")?.value) || 0;
  const liters = parseFloat(document.getElementById("calc-liters")?.value) || 0;
  const price = parseFloat(document.getElementById("calc-price")?.value) || 0;
  const tank = parseFloat(document.getElementById("calc-tank")?.value) || 0;
  const reserve = parseFloat(document.getElementById("calc-reserve")?.value) || 0;
  const daily = parseFloat(document.getElementById("calc-daily")?.value) || 0;

  const mileageEl = document.getElementById("res-mileage");
  const costKmEl = document.getElementById("res-costkm");
  const usableEl = document.getElementById("res-usable");
  const daysEl = document.getElementById("res-days");
  if (!mileageEl || !costKmEl || !usableEl || !daysEl) return;

  if (dist <= 0 || liters <= 0 || tank <= 0) {
    mileageEl.textContent = "—";
    costKmEl.textContent = "—";
    usableEl.textContent = "—";
    daysEl.textContent = "—";
    return;
  }

  const mileage = dist / liters;
  const costPerKm = price > 0 ? price / mileage : 0;
  const safeReserve = Math.min(Math.max(reserve, 0), tank * 0.45);
  const usableLiters = Math.max(0, tank - safeReserve);
  const usableKm = usableLiters * mileage;
  const days = daily > 0 ? usableKm / daily : 0;

  mileageEl.textContent = `${mileage.toFixed(1)} km/L`;
  costKmEl.textContent = price > 0 ? `₹${costPerKm.toFixed(2)}` : "—";
  usableEl.textContent = `${Math.round(usableKm)} km`;
  if (daily <= 0) {
    daysEl.textContent = "—";
  } else if (days < 1) {
    daysEl.textContent = currentLang === "hi" ? "Aaj bharwa lo!" : "Refuel today";
  } else {
    daysEl.textContent = currentLang === "hi"
      ? `~${Math.round(days)} din baad`
      : `In ~${Math.round(days)} days`;
  }
}

async function copyText(text, successMsg) {
  try {
    await navigator.clipboard.writeText(text);
    showToast(successMsg);
  } catch {
    showToast(currentLang === "hi" ? "Copy nahi ho paya — manually select karein" : "Copy failed — select and copy manually");
  }
}

async function loadDownloadCounts() {
  const heroEl = document.getElementById("hero-downloads");
  const totalEl = document.getElementById("spec-total-downloads");
  const latestEl = document.getElementById("spec-latest-downloads");
  if (!heroEl && !totalEl && !latestEl) return;

  try {
    const res = await fetch(DOWNLOAD_CONFIG.releasesApiUrl, {
      headers: { Accept: "application/vnd.github+json" },
      cache: "no-store"
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const releases = await res.json();
    if (!Array.isArray(releases)) throw new Error("Unexpected response");

    let totalDownloads = 0;
    let latestDownloads = 0;

    releases.forEach((rel) => {
      if (!Array.isArray(rel.assets)) return;
      rel.assets.forEach((asset) => {
        if (typeof asset.name === "string" && asset.name.toLowerCase().endsWith(".apk")) {
          const count = Number(asset.download_count) || 0;
          totalDownloads += count;
          if (rel.tag_name === DOWNLOAD_CONFIG.version) {
            latestDownloads += count;
          }
        }
      });
    });

    const fmtTotal = totalDownloads.toLocaleString("en-IN");
    const fmtLatest = latestDownloads.toLocaleString("en-IN");
    if (heroEl) heroEl.textContent = fmtTotal;
    if (totalEl) totalEl.textContent = fmtTotal;
    if (latestEl) latestEl.textContent = fmtLatest;
  } catch {
    // Keep clean placeholder if offline or GitHub API rate-limited; never show fake numbers.
    if (heroEl && heroEl.textContent.trim() === "") heroEl.textContent = "—";
    if (totalEl && totalEl.textContent.trim() === "") totalEl.textContent = "—";
    if (latestEl && latestEl.textContent.trim() === "") latestEl.textContent = "—";
  }
}

document.addEventListener("DOMContentLoaded", () => {
  const apkBtn = document.getElementById("direct-apk-btn");
  if (apkBtn) {
    apkBtn.href = DOWNLOAD_CONFIG.apkUrl;
    apkBtn.addEventListener("click", () => {
      setTimeout(loadDownloadCounts, 4000);
    });
  }

  const shaEl = document.getElementById("sha256-value");
  if (shaEl) {
    shaEl.textContent = DOWNLOAD_CONFIG.sha256;
  }

  document.getElementById("lang-toggle")?.addEventListener("click", () => {
    applyLanguage(currentLang === "en" ? "hi" : "en");
  });

  const menuToggle = document.getElementById("menu-toggle");
  const mobileMenu = document.getElementById("mobile-menu");
  menuToggle?.addEventListener("click", () => {
    const isHidden = mobileMenu.hidden;
    mobileMenu.hidden = !isHidden;
    menuToggle.setAttribute("aria-expanded", String(isHidden));
  });

  mobileMenu?.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      mobileMenu.hidden = true;
      menuToggle?.setAttribute("aria-expanded", "false");
    });
  });

  ["calc-dist", "calc-liters", "calc-price", "calc-tank", "calc-reserve", "calc-daily"].forEach((id) => {
    document.getElementById(id)?.addEventListener("input", updateCalculator);
  });

  document.getElementById("copy-sha-btn")?.addEventListener("click", () => {
    copyText(
      DOWNLOAD_CONFIG.sha256,
      currentLang === "hi" ? "SHA-256 copy ho gaya!" : "SHA-256 copied!"
    );
  });

  document.getElementById("copy-link-btn")?.addEventListener("click", () => {
    copyText(
      DOWNLOAD_CONFIG.apkUrl,
      currentLang === "hi" ? "Download link copy ho gaya!" : "Download link copied!"
    );
  });

  updateCalculator();
  loadDownloadCounts();
});
