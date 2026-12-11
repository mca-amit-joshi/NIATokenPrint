APK BANANE KE 2 TARIKE
A) Android Studio: Open > is folder ko kholein > Build > Build APK(s)
B) GitHub (bina Android Studio): is folder ki saari files ek private GitHub repo me upload karein
   > Actions tab > "Build APK" > Run workflow > Artifacts se NIATokenPrint-apk download karein.

PEHLE: MainActivity.kt me siteUrl badlein.

WEBSITE me printThermal() badlein:

async function printThermal() {
  const dataUrl = await buildSlipImage();
  if (window.Android && Android.printImage) { Android.printImage(dataUrl); return; }
  const img = $('#printImg'); img.src = dataUrl;
  try { await img.decode(); } catch (e) {}
  setTimeout(() => window.print(), 200);
}
