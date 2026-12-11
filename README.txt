NIA Token Print v1.4
Menu (neeche) -> Printer & Page Setting / Saved Slips / Reload
Printer na mile to Preview + Save PDF + System Print + Saved Slips se baad me print.
Setting me "Printer nahi - sirf Preview/PDF" mode bhi hai.

NIA logo hamesha ke liye: logo.png ko app/src/main/res/drawable/nia_logo.png naam se rakhein.

Website me printThermal():
async function printThermal() {
  const dataUrl = await buildSlipImage();
  if (window.Android && Android.printImage) { Android.printImage(dataUrl); return; }
  const img = $('#printImg'); img.src = dataUrl;
  try { await img.decode(); } catch (e) {}
  setTimeout(() => window.print(), 200);
}
