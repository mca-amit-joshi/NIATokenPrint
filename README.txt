NIA Token Print v1.3
- Print se pehle Preview (Print / Save PDF / System Print)
- Printer range me na ho to bhi Preview aur PDF
- Page setup: paper 80/72/58mm, scale, darkness, copies, feed, auto-cut
- Splash screen + NIA logo (website ke logo.png se apne aap)

NIA logo app me hamesha rakhne ke liye (optional):
  logo.png ko is naam se rakhein: app/src/main/res/drawable/nia_logo.png  (chhote akshar, bina space)
  (res/drawable folder GitHub par Add file > Create new file se banayein ya upload karein)

Website me printThermal():
async function printThermal() {
  const dataUrl = await buildSlipImage();
  if (window.Android && Android.printImage) { Android.printImage(dataUrl); return; }
  const img = $('#printImg'); img.src = dataUrl;
  try { await img.decode(); } catch (e) {}
  setTimeout(() => window.print(), 200);
}
