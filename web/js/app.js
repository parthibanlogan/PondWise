// PondWise page logic: inputs -> settings text -> Java engine (worker) -> results.
import { call, callJson } from './api.js';
import { SiteMap, legendHtml } from './map.js';
import { hydrographChart, stageChart, depthChart, searchChart } from './charts.js';
import { pondDrawing } from './drawing.js';

const $ = (id) => document.getElementById(id);
const fx = (x, d = 2) => (x === null || x === undefined || Number.isNaN(x)) ? 'n/a' : Number(x).toFixed(d);
const int = (x) => Math.round(x).toLocaleString('en-IN');
const state = { grid: null, map: null, site: { row: 80, col: 6, size: 8 }, csv: '', csvName: '', result: null, zoom: false, presets: [] };

/* ---------- theme, menu ---------- */
$('theme').onclick = () => {
  const dark = document.documentElement.getAttribute('data-theme') !== 'dark';
  document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light');
  try { localStorage.setItem('pondwise-theme', dark ? 'dark' : 'light'); } catch (e) { /* storage unavailable */ }
  if (state.result) render(state.result);
};
try { const t = localStorage.getItem('pondwise-theme'); if (t) document.documentElement.setAttribute('data-theme', t); } catch (e) { /* ignore */ }
$('menu').onclick = () => $('nav').classList.toggle('open');
$('nav').addEventListener('click', () => $('nav').classList.remove('open'));

/* ---------- inputs ---------- */
function updateLawn() {
  const lawn = 100 - Number($('roof').value) - Number($('paved').value);
  $('lawn').value = lawn >= 5 ? lawn.toFixed(0) : 'too little';
}
['roof', 'paved'].forEach((id) => $(id).addEventListener('input', updateLawn));
$('outlet').addEventListener('change', () => { $('small').disabled = $('outlet').value !== 'twoStage'; });

function settings() {
  const s = state.site;
  const lines = [
    '# PondWise settings (key = value). Load them in the console program or the Android app.',
    'title = PondWise design',
    'row = ' + s.row, 'col = ' + s.col, 'size = ' + s.size,
    'soil = ' + $('soil').value,
    'roofPercent = ' + $('roof').value, 'pavedPercent = ' + $('paved').value,
    'outlet = ' + $('outlet').value, 'smallStormFactor = ' + $('small').value,
    'activeDepth = ' + $('depth').value, 'allowableRatio = ' + $('ratio').value,
    'rainFactor = ' + $('factor').value, 'sideSlope = ' + $('slope').value,
    'lengthToWidth = ' + $('lw').value, 'orificeHeight = ' + $('orh').value,
    'orificeCd = ' + $('cd').value, 'spillwayLength = ' + $('spl').value,
    'freeboard = ' + $('fb').value, 'tcPreMinutes = ' + $('tcpre').value, 'tcPostMinutes = ' + $('tcpost').value
  ];
  return lines.join('\n') + '\n';
}

function setSite(row, col, size) {
  const g = state.grid;
  size = Math.max(3, Math.min(30, size));
  row = Math.max(0, Math.min(g.rows - size, row));
  col = Math.max(0, Math.min(g.cols - size, col));
  state.site = { row, col, size };
  $('size').value = size;
  const ha = size * size * g.cellSizeX * g.cellSizeY / 1e4;
  $('size-out').textContent = size + ' x ' + size + ' cells (' + ha.toFixed(1) + ' ha)';
  state.map.draw(state.site, state.result ? state.result.site : null);
}

$('size').addEventListener('input', () => {
  const s = state.site, n = Number($('size').value), c = (s.size - n) / 2;
  setSite(Math.round(s.row + c), Math.round(s.col + c), n);
});

$('rain-file').addEventListener('change', async (e) => {
  const file = e.target.files[0];
  if (!file) return;
  state.csv = await file.text();
  state.csvName = file.name;
  $('rain-info').textContent = 'Using uploaded rainfall: ' + file.name;
  $('rain-clear').hidden = false;
});
$('rain-clear').onclick = () => {
  state.csv = ''; state.csvName = ''; $('rain-file').value = '';
  $('rain-info').textContent = ''; $('rain-clear').hidden = true;
};

/* ---------- run ---------- */
async function run() {
  $('run').disabled = true;
  $('status').innerHTML = '<span class="spinner"></span> Designing...';
  const t0 = performance.now();
  try {
    const r = await callJson('design', settings(), state.csv);
    state.result = r;
    render(r);
    $('status').textContent = 'Done in ' + ((performance.now() - t0) / 1000).toFixed(2) + ' s.';
    $('depth-status').textContent = '';
  } catch (err) {
    $('status').innerHTML = '<span class="no">Input problem:</span> ' + escapeHtml(err.message);
  } finally {
    $('run').disabled = false;
  }
}
$('run').onclick = run;

function escapeHtml(s) {
  return String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
}

/* ---------- results ---------- */
function stat(label, value, unit, sub, cls) {
  const compact = String(value).length > 12 ? ' compact' : '';
  return '<div class="stat ' + (cls || '') + '"><div class="label">' + label + '</div><div class="value' + compact + '">' + value
    + ' <span class="unit">' + unit + '</span></div>' + (sub ? '<div class="sub">' + sub + '</div>' : '') + '</div>';
}

function table(el, head, rows, numFrom = 1) {
  const th = head.map((h, i) => '<th' + (i >= numFrom ? ' class="num"' : '') + '>' + h + '</th>').join('');
  const tr = rows.map((r) => '<tr>' + r.map((c, i) => '<td' + (i >= numFrom ? ' class="num"' : '') + '>' + c + '</td>').join('') + '</tr>').join('');
  el.innerHTML = '<thead><tr>' + th + '</tr></thead><tbody>' + tr + '</tbody>';
}

function render(r) {
  ['results', 'validation'].forEach((id) => { $(id).hidden = false; });
  const d = r.design, ro = d.routed, p = d.pond;
  state.map.draw(state.site, r.site);
  const ok = d.feasible && ro && ro.peakOutflow <= d.allowableOutflow * 1.001;
  $('verdict').className = 'notice ' + (ok ? 'ok' : 'bad');
  $('verdict').innerHTML = ok
    ? '<b>Design found.</b> A pond holding <b>' + int(ro.requiredStorageM3) + ' m³</b> (floor ' + fx(p.floorLengthM, 1) + ' m x '
      + fx(p.floorWidthM, 1) + ' m, ' + fx(p.activeDepthM, 2) + ' m deep to the spillway) keeps the peak leaving the '
      + fx(r.site.areaHa, 1) + ' ha site at <b>' + fx(ro.peakOutflow, 3) + ' m³/s</b>, at or below the pre-development peak of '
      + fx(r.pre.peak, 3) + ' m³/s. Without the pond the peak would be ' + fx(r.post.peak, 3) + ' m³/s.'
    : '<b>No pond within the search limits meets the rule.</b> Try a deeper pond, a larger allowed ratio or less paving.';
  const outletText = d.upperOrifice
    ? fx(d.orifice.widthM * 1000, 0) + ' mm low + ' + fx(d.upperOrifice.widthM * 1000, 0) + ' mm upper'
    : fx(d.orifice.widthM * 1000, 0) + ' mm wide';
  $('kpis').innerHTML = [
    stat('Storage needed', ro ? int(ro.requiredStorageM3) : 'n/a', 'm³', 'capacity to the crest ' + int(p.capacityM3) + ' m³'),
    stat('Land taken', int(p.footprintM2), 'm²', fx(p.footprintSharePct, 1) + '% of the site, top ' + fx(p.topLengthM, 1) + ' x ' + fx(p.topWidthM, 1) + ' m'),
    stat('Peak flow out', ro ? fx(ro.peakOutflow, 3) : 'n/a', 'm³/s', 'allowed ' + fx(d.allowableOutflow, 3) + '; no pond ' + fx(r.post.peak, 3), ok ? 'good' : 'bad'),
    stat('Peak water level', ro ? fx(ro.maxStageM, 2) : 'n/a', 'm', 'crest ' + fx(p.activeDepthM, 2) + ' m, bank ' + fx(p.bankDepthM, 2) + ' m'),
    stat('Orifices (' + fx(d.orifice.heightM * 1000, 0) + ' mm high)', outletText, '', d.upperOrifice ? 'upper invert ' + fx(d.upperOrifice.invertM, 2) + ' m' : 'invert at the floor'),
    stat('Runoff before / after', fx(r.pre.runoffMm, 1) + ' / ' + fx(r.post.runoffMm, 1), 'mm', 'CN ' + fx(r.pre.weightedCn, 1) + ' / ' + fx(r.post.weightedCn, 1)),
    stat('Storm', fx(r.storm.totalMm, 1), 'mm', r.storm.hours + ' h, wettest hour ' + fx(r.storm.maxHourMm, 1) + ' mm'),
    stat('Empties in', ro && ro.drainHours !== null ? fx(ro.drainHours, 1) : 'n/a', 'h', 'from peak level to 5% of peak storage')
  ].join('');
  hydrographChart(r, state.zoom);
  stageChart(r);
  $('stage-note').textContent = 'Model step ' + r.storm.stepMinutes + ' min. Peak level ' + fx(ro ? ro.maxStageM : NaN, 3)
    + ' m at ' + fx(ro ? ro.timeOfPeakOutflowH : NaN, 1) + ' h after the storm began.';
  $('drawing').innerHTML = pondDrawing(r);
  import('./pond3d.js').then((m) => m.showPond($('view3d'), r)).catch((e) => {
    $('view3d').innerHTML = '<p class="small" style="color:#fff;padding:10px">3D view not available: ' + escapeHtml(e.message) + '</p>';
  });
  table($('t-scen'), ['Storm', 'Rain (mm)', 'Before (m³/s)', 'After, no pond', 'Leaving pond', 'Peak level (m)', 'Spillway (m³/s)', 'Rule met'],
    d.scenarios.map((s) => {
      const target = s.factor === 1 || (d.outletType === 'twoStage' && Math.abs(s.factor - d.smallStormFactor) < 1e-9);
      const verdict = s.overtopped ? '<span class="no">overtops</span>'
        : s.meetsPre ? '<span class="yes">yes</span>' : (target ? '<span class="no">no</span>' : '<span class="info-cell">above (not targeted)</span>');
      return [fx(s.factor, 2) + ' x' + (target ? ' (design)' : ''), fx(s.rainMm, 1), fx(s.prePeak, 3), fx(s.postPeak, 3),
        fx(s.routedPeak, 3), fx(s.maxStageM, 2), fx(s.spillwayPeak, 3), verdict];
    }));
  table($('t-ssd'), ['Level (m)', 'Area (m²)', 'Storage (m³)', 'Low orifice', 'Upper orifice', 'Spillway', 'Total (m³/s)'],
    d.ssd.map((x) => [fx(x.h, 2), int(x.area), int(x.storage), fx(x.orifice, 3), fx(x.upper, 3), fx(x.spillway, 3), fx(x.total, 3)]));
  const site = r.site;
  const rows = [
    ['Site cells', site.size + ' x ' + site.size + ' from row ' + site.row + ', column ' + site.col],
    ['Area', fx(site.areaHa, 2) + ' ha'],
    ['Centre', fx(site.centreLat, 4) + ' N, ' + fx(site.centreLon, 4) + ' E'],
    ['Elevation', fx(site.minElevation, 1) + ' to ' + fx(site.maxElevation, 1) + ' m (relief ' + fx(site.reliefM, 1) + ' m)'],
    ['Flow length, slope', fx(site.flowLengthM, 0) + ' m, ' + fx(100 * site.slopeMeasured, 2) + '% (used ' + fx(100 * site.slopeUsed, 2) + '%)'],
    ['Soil group', site.soil]
  ];
  site.landCover.forEach((c) => rows.push(['Today: ' + c.name, fx(100 * c.share, 1) + '%, CN ' + c.cn + ' (' + c.tr55 + ')']));
  r.post.surfaces.forEach((c) => rows.push(['After: ' + c.label, fx(100 * c.share, 1) + '%, CN ' + fx(c.cn, 0)]));
  rows.push(['Tc before / after', fx(r.pre.tcMinutes, 1) + ' / ' + fx(r.post.tcMinutes, 1) + ' min (Kirpich factor ' + fx(r.pre.kirpichFactor, 2) + ' / ' + fx(r.post.kirpichFactor, 2) + ')']);
  rows.push(['Peak before / after', fx(r.pre.peak, 3) + ' / ' + fx(r.post.peak, 3) + ' m³/s']);
  rows.push(['Storm', r.storm.source + '; ' + r.storm.firstLabel + ' to ' + r.storm.lastLabel + (r.storm.factor !== 1 ? ', x ' + fx(r.storm.factor, 2) : '')]);
  table($('t-site'), ['Item', 'Value'], rows, 9);
  renderChecks(r);
  searchChart(r);
  $('notes').innerHTML = r.notes.length ? r.notes.map((n) => '<li>' + escapeHtml(n) + '</li>').join('') : '<li>No warnings for this site and layout.</li>';
}

function renderChecks(r) {
  const d = r.design, ro = d.routed, items = [];
  const add = (cls, html) => items.push('<li class="' + cls + '">' + html + '</li>');
  if (!ro) { $('checks').innerHTML = '<li class="fail">No routing result.</li>'; return; }
  add(ro.peakOutflow <= d.allowableOutflow * 1.001 ? 'pass' : 'fail', '<b>Design rule:</b> routed peak ' + fx(ro.peakOutflow, 3)
    + ' m³/s, allowed ' + fx(d.allowableOutflow, 3) + ' m³/s (' + fx(d.allowableRatio, 2) + ' x pre-development).');
  if (d.smallStorm) {
    add(d.smallStorm.peakOutflow <= d.smallStorm.allowable * 1.001 ? 'pass' : 'fail', '<b>Small storm (' + fx(d.smallStormFactor, 2)
      + ' x):</b> routed peak ' + fx(d.smallStorm.peakOutflow, 3) + ' m³/s, allowed ' + fx(d.smallStorm.allowable, 3) + ' m³/s.');
  }
  add(ro.maxStageM <= d.pond.activeDepthM + 1e-6 ? 'pass' : 'fail', '<b>Spillway not used</b> in the design storm: peak level '
    + fx(ro.maxStageM, 3) + ' m, crest ' + fx(d.pond.activeDepthM, 2) + ' m.');
  add(Math.abs(ro.massBalanceErrorM3) <= 1e-6 * ro.inflowVolumeM3 ? 'pass' : 'fail', '<b>Mass balance:</b> inflow '
    + int(ro.inflowVolumeM3) + ' m³ = outflow ' + int(ro.outflowVolumeM3) + ' m³ + water left ' + fx(ro.finalStorageM3, 1)
    + ' m³ (error ' + fx(ro.massBalanceErrorM3, 6) + ' m³).');
  add(ro.requiredStorageM3 >= ro.minimumStorageM3 ? 'pass' : 'fail', '<b>Independent lower bound:</b> no outlet limited to the allowed peak could manage with less than '
    + int(ro.minimumStorageM3) + ' m³; PondWise needs ' + int(ro.requiredStorageM3) + ' m³ (' + fx(ro.storageOverMinimum, 2)
    + ' x), because an orifice releases less than the allowed peak until the pond is full.');
  add(ro.tableMismatchPct < 0.1 ? 'pass' : 'fail', '<b>Routing table accuracy:</b> largest difference between routed outflow and the rating curve '
    + fx(ro.tableMismatchPct, 3) + '% of the inflow peak.');
  const over = d.scenarios.filter((s) => s.overtopped);
  add(over.length === 0 ? 'pass' : 'fail', '<b>Bank safety:</b> ' + (over.length === 0
    ? 'no overtopping up to 1.5 x the design storm (spillway ' + fx(d.spillway.lengthM, 1) + ' m long).'
    : 'the bank overtops in ' + over.map((s) => fx(s.factor, 2) + ' x').join(', ') + '; lengthen the spillway or raise the bank.'));
  if (d.tr55) {
    add('info', '<b>TR-55 shortcut (comparison only):</b> ' + int(d.tr55.storageM3) + ' m³, ' + fx(d.tr55.ratioToRouted, 2)
      + ' x the routed storage. The shortcut assumes a 24-hour Type II storm; a 96-hour cyclone spreads the runoff, so a large difference is expected.');
  }
  add('info', '<b>Unit hydrograph scaling:</b> tabulated curve rescaled by ' + fx(r.post.uhVolumeCorrection, 4) + ' so that it holds exactly 1 mm.');
  $('checks').innerHTML = items.join('');
  const n = d.outletType === 'twoStage' ? d.stageOptions.filter((o) => o.valid).length : d.trials.length;
  $('search-note').textContent = d.outletType === 'twoStage'
    ? 'Two-stage outlet: ' + n + ' heights for the upper orifice were tried; the chosen one, ' + fx(d.upperOrifice ? d.upperOrifice.invertM : NaN, 2)
      + ' m, needs the smallest floor. Each width came from a bisection search (routing the storm about 20 times).'
    : 'Single orifice: the floor width was doubled until the water stayed below the crest, then halved ' + n + ' trials in total (bisection, tolerance 0.01 m).';
}

$('zoom').onclick = () => {
  state.zoom = !state.zoom;
  $('zoom').textContent = state.zoom ? 'Whole storm' : 'Zoom to peak';
  if (state.result) hydrographChart(state.result, state.zoom);
};

$('depth-run').onclick = async () => {
  $('depth-run').disabled = true;
  $('depth-status').innerHTML = '<span class="spinner"></span> Redesigning for 7 depths...';
  try {
    const j = await callJson('depthChart', settings(), state.csv);
    depthChart(j.rows);
    $('depth-status').textContent = 'Deeper ponds take less land but need a deeper excavation and outlet.';
  } catch (e) {
    $('depth-status').textContent = e.message;
  } finally {
    $('depth-run').disabled = false;
  }
};

/* ---------- downloads ---------- */
function download(name, text, type) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([text], { type }));
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1000);
}
$('dl-csv').onclick = () => {
  const s = state.result.series;
  const lines = ['# PondWise hydrographs; values are block maxima of ' + s.blockSteps + ' model step(s) of '
    + (s.modelStepHours * 60).toFixed(0) + ' min', 't_hours,before_m3s,after_no_pond_m3s,leaving_pond_m3s,water_level_m'];
  s.tHours.forEach((t, i) => lines.push([t, s.pre[i], s.post[i], s.outflow[i], s.stage[i]].join(',')));
  download('pondwise_hydrographs.csv', lines.join('\n') + '\n', 'text/csv');
};
$('dl-json').onclick = () => download('pondwise_result.json', JSON.stringify(state.result, null, 1), 'application/json');
$('dl-settings').onclick = () => download('pondwise_settings.txt', settings(), 'text/plain');
$('print').onclick = () => window.print();

/* ---------- start ---------- */
async function start() {
  $('lc-legend').innerHTML = legendHtml();
  updateLawn();
  try {
    const [gridText, loaded, presets] = await Promise.all([
      fetch('data/vellore_hills_grid.json').then((r) => r.text()), call('load'), callJson('presets')]);
    const init = JSON.parse(loaded.result);
    if (init.error) throw new Error(init.error);
    state.grid = JSON.parse(gridText);
    state.presets = presets;
    $('engine-kind').textContent = loaded.kind;
    state.map = new SiteMap($('map'), $('map-hud'), state.grid, (row, col) => {
      const n = state.site.size;
      setSite(row - Math.floor(n / 2), col - Math.floor(n / 2), n);
    });
    $('presets').innerHTML = presets.map((p, i) => '<button class="btn sm" data-i="' + i + '" title="' + escapeHtml(p.why) + '">' + escapeHtml(p.name) + '</button>').join('');
    $('presets').querySelectorAll('button').forEach((b) => {
      b.onclick = () => { const p = presets[Number(b.dataset.i)]; setSite(p.row, p.col, p.size); };
    });
    const p0 = presets[0];
    setSite(p0.row, p0.col, p0.size);
    $('run').disabled = false;
    $('status').textContent = 'Ready. Engine: ' + loaded.kind + '.';
    if (new URLSearchParams(location.search).has('auto')) run();
  } catch (e) {
    $('status').innerHTML = '<span class="no">Could not start:</span> ' + escapeHtml(e.message);
  }
}
start();

if ('serviceWorker' in navigator && location.protocol === 'https:') {
  navigator.serviceWorker.register('sw.js').catch(() => { /* offline mode is optional */ });
}
