// Plan and long section of the designed pond as a scalable SVG drawing with dimensions.
const f = (x, d = 1) => Number(x).toFixed(d);

export function pondDrawing(r) {
  const p = r.design.pond, d = r.design, routed = d.routed;
  const L = p.floorLengthM, W = p.floorWidthM, z = p.sideSlope;
  const H = p.bankDepthM, Hs = p.activeDepthM;
  const TL = p.topLengthM, TW = p.topWidthM;
  const hMax = routed ? routed.maxStageM : Hs;
  const hSmall = d.smallStorm ? d.smallStorm.maxStageM : null;
  const width = 640, pad = 30, right = 170;   // right margin keeps the level labels inside
  // plan (top half)
  const sPlan = Math.min((width - pad - right) / TL, 150 / TW);
  const px = (x) => pad + (x + TL / 2) * sPlan;
  const py = (y) => 40 + (y + TW / 2) * sPlan;
  const planH = TW * sPlan;
  // section (bottom half), vertical exaggeration so the depth is readable
  const sx = (width - pad - right) / TL;
  const vex = Math.max(1, Math.min(12, 120 / (H * sx)));
  const sy = sx * vex;
  const top0 = 40 + planH + 70;
  const qx = (x) => pad + (x + TL / 2) * sx;
  const qy = (h) => top0 + (H - h) * sy;
  const half = (h) => L / 2 + z * h;
  const height = top0 + H * sy + 60;
  const s = [];
  s.push(`<svg viewBox="0 0 ${width} ${height}" xmlns="http://www.w3.org/2000/svg" role="img">`);
  s.push(`<text x="${pad}" y="22" font-weight="600">Plan (top of bank ${f(TL)} m x ${f(TW)} m)</text>`);
  s.push(`<rect class="ground" x="${px(-TL / 2) - 10}" y="${py(-TW / 2) - 10}" width="${TL * sPlan + 20}" height="${TW * sPlan + 20}" rx="4"/>`);
  s.push(`<rect class="outline" x="${px(-TL / 2)}" y="${py(-TW / 2)}" width="${TL * sPlan}" height="${TW * sPlan}" fill="#e8dcc3"/>`);
  const wl = L + 2 * z * hMax, ww = W + 2 * z * hMax;
  s.push(`<rect class="water" x="${px(-wl / 2)}" y="${py(-ww / 2)}" width="${wl * sPlan}" height="${ww * sPlan}"/>`);
  s.push(`<rect class="floor" fill-opacity=".35" x="${px(-L / 2)}" y="${py(-W / 2)}" width="${L * sPlan}" height="${W * sPlan}"/>`);
  s.push(`<text x="${px(0)}" y="${py(0) + 4}" text-anchor="middle">floor ${f(L)} x ${f(W)} m</text>`);
  // outlet marker on the right-hand end
  s.push(`<rect x="${px(TL / 2) - 3}" y="${py(0) - 7}" width="12" height="14" fill="#0f2c59"/>`);
  s.push(`<text x="${px(TL / 2) + 14}" y="${py(0) + 4}">outlet</text>`);
  // section
  s.push(`<text x="${pad}" y="${top0 - 26}" font-weight="600">Long section (vertical scale x ${f(vex, 0)})</text>`);
  const ground = `M ${qx(-TL / 2) - 20} ${qy(H)} L ${qx(-half(H))} ${qy(H)} L ${qx(-L / 2)} ${qy(0)} L ${qx(L / 2)} ${qy(0)} L ${qx(half(H))} ${qy(H)} L ${qx(TL / 2) + 20} ${qy(H)} L ${qx(TL / 2) + 20} ${qy(-0.4 * H)} L ${qx(-TL / 2) - 20} ${qy(-0.4 * H)} Z`;
  s.push(`<path class="ground" d="${ground}"/>`);
  s.push(`<path class="water" d="M ${qx(-half(hMax))} ${qy(hMax)} L ${qx(-L / 2)} ${qy(0)} L ${qx(L / 2)} ${qy(0)} L ${qx(half(hMax))} ${qy(hMax)} Z"/>`);
  if (hSmall !== null) {
    s.push(`<line class="water2" x1="${qx(-half(hSmall))}" y1="${qy(hSmall)}" x2="${qx(half(hSmall))}" y2="${qy(hSmall)}"/>`);
  }
  s.push(`<line class="crest" x1="${qx(-half(Hs))}" y1="${qy(Hs)}" x2="${qx(half(Hs))}" y2="${qy(Hs)}"/>`);
  // orifices at the outlet end
  const ox = qx(L / 2) + 2;
  s.push(`<rect x="${ox}" y="${qy(d.orifice.heightM)}" width="7" height="${d.orifice.heightM * sy}" fill="#0f2c59"/>`);
  if (d.upperOrifice) {
    const u = d.upperOrifice;
    s.push(`<rect x="${qx(half(u.invertM)) + 2}" y="${qy(u.invertM + u.heightM)}" width="7" height="${u.heightM * sy}" fill="#0f2c59"/>`);
  }
  // level labels on the right, pushed apart so that close levels do not overlap
  const lx = qx(TL / 2) + 26;
  const levels = [[H, 'bank ' + f(H, 2) + ' m'], [Hs, 'spillway crest ' + f(Hs, 2) + ' m'],
    [hMax, 'design storm peak ' + f(hMax, 2) + ' m'], [0, 'floor 0.00 m']];
  if (hSmall !== null) levels.push([hSmall, 'small storm peak ' + f(hSmall, 2) + ' m']);
  levels.sort((a, b) => b[0] - a[0]);
  let lastY = -1e9;
  levels.forEach(([h, text]) => {
    const y = Math.max(qy(h), lastY + 13);
    lastY = y;
    s.push(`<polyline class="dim" points="${qx(half(h))},${qy(h)} ${lx - 10},${qy(h)} ${lx - 4},${y}"/><text x="${lx}" y="${y + 4}">${text}</text>`);
  });
  // horizontal dimensions
  const dy = qy(0) + 26;
  s.push(`<line class="dim" x1="${qx(-L / 2)}" y1="${dy}" x2="${qx(L / 2)}" y2="${dy}"/><text x="${qx(0)}" y="${dy + 14}" text-anchor="middle">floor length ${f(L)} m; side slope 1:${f(z)}</text>`);
  s.push('</svg>');
  return s.join('');
}
