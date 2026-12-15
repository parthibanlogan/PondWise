// Chart.js helpers (Chart is loaded globally from vendor/chartjs).
const charts = {};

function css(name) {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim() || '#555';
}

function make(id, config) {
  if (charts[id]) charts[id].destroy();
  charts[id] = new Chart(document.getElementById(id), config);
  return charts[id];
}

export function axisLabel(storm) {
  // Model time 0 is the start of the first rainfall hour. ERA5 labels are hour-ending IST times.
  const m = /^(\d{4})-(\d\d)-(\d\d) (\d\d):(\d\d)/.exec(storm.labels[0] || '');
  if (!m) return (t) => 't = ' + t.toFixed(0) + ' h';
  const start = Date.UTC(+m[1], +m[2] - 1, +m[3], +m[4], +m[5]) - 3600e3;
  const mon = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  return (t) => {
    const d = new Date(start + t * 3600e3);
    return d.getUTCDate() + ' ' + mon[d.getUTCMonth()] + ' ' + String(d.getUTCHours()).padStart(2, '0') + ':'
      + String(d.getUTCMinutes()).padStart(2, '0');
  };
}

export function hydrographChart(r, zoom) {
  const s = r.series, label = axisLabel(r.storm);
  const pts = (ys) => s.tHours.map((t, i) => ({ x: t, y: ys[i] }));
  const rain = r.storm.hourlyMm.map((v, i) => ({ x: i + 0.5, y: v }));
  let xmin = 0, xmax = s.tHours[s.tHours.length - 1];
  if (zoom) {
    const tp = r.post.timeOfPeakH;
    xmin = Math.max(0, Math.floor(tp - 6)); xmax = xmin + 16;
  }
  return make('chart-q', {
    data: { datasets: [
      { type: 'bar', label: 'Rainfall (mm/h)', data: rain, yAxisID: 'yr', backgroundColor: 'rgba(90,110,140,.35)', barPercentage: 1, categoryPercentage: 1 },
      { type: 'line', label: 'Before development', data: pts(s.pre), borderColor: '#1d7a46', borderWidth: 2, pointRadius: 0, tension: 0 },
      { type: 'line', label: 'After, no pond', data: pts(s.post), borderColor: '#b3261e', borderWidth: 2, pointRadius: 0, borderDash: [6, 3] },
      { type: 'line', label: 'After, leaving the pond', data: pts(s.outflow), borderColor: '#0b6e8a', borderWidth: 2.5, pointRadius: 0 },
      { type: 'line', label: 'Allowed peak', data: [{ x: xmin, y: r.design.allowableOutflow }, { x: xmax, y: r.design.allowableOutflow }], borderColor: '#9a5b00', borderWidth: 1, borderDash: [2, 3], pointRadius: 0 }
    ] },
    options: {
      animation: false, maintainAspectRatio: false, parsing: true, normalized: true,
      interaction: { mode: 'nearest', axis: 'x', intersect: false },
      scales: {
        x: { type: 'linear', min: xmin, max: xmax, ticks: { callback: (v) => label(v), stepSize: zoom ? 2 : 24, maxRotation: 0, autoSkipPadding: 24, includeBounds: false }, title: { display: true, text: 'Time (IST)' } },
        y: { beginAtZero: true, title: { display: true, text: 'Flow (m³/s)' } },
        yr: { position: 'right', reverse: true, beginAtZero: true, max: Math.max(5, r.storm.maxHourMm * 3), grid: { drawOnChartArea: false }, title: { display: true, text: 'Rain (mm/h)' } }
      },
      plugins: { tooltip: { callbacks: { title: (items) => label(items[0].parsed.x) } }, legend: { labels: { boxWidth: 14 } } }
    }
  });
}

export function stageChart(r) {
  const s = r.series, label = axisLabel(r.storm), p = r.design.pond;
  const pts = s.tHours.map((t, i) => ({ x: t, y: s.stage[i] }));
  const xmax = s.tHours[s.tHours.length - 1];
  const flat = (y) => [{ x: 0, y }, { x: xmax, y }];
  const ds = [
    { label: 'Water level', data: pts, borderColor: '#0b6e8a', backgroundColor: 'rgba(11,110,138,.15)', fill: true, pointRadius: 0, borderWidth: 2 },
    { label: 'Spillway crest', data: flat(p.activeDepthM), borderColor: '#b3261e', borderDash: [6, 3], pointRadius: 0, borderWidth: 1.5 },
    { label: 'Top of bank', data: flat(p.bankDepthM), borderColor: '#5a6575', pointRadius: 0, borderWidth: 1 }
  ];
  if (r.design.upperOrifice) {
    ds.push({ label: 'Upper orifice invert', data: flat(r.design.upperOrifice.invertM), borderColor: '#9a5b00', borderDash: [2, 3], pointRadius: 0, borderWidth: 1.5 });
  }
  return make('chart-h', {
    type: 'line', data: { datasets: ds },
    options: {
      animation: false, maintainAspectRatio: false,
      interaction: { mode: 'nearest', axis: 'x', intersect: false },
      scales: {
        x: { type: 'linear', min: 0, max: xmax, ticks: { callback: (v) => label(v), stepSize: 24, maxRotation: 0, autoSkipPadding: 24, includeBounds: false } },
        y: { beginAtZero: true, max: Math.ceil((p.bankDepthM + 0.2) * 10) / 10, title: { display: true, text: 'Depth above floor (m)' } }
      },
      plugins: { tooltip: { callbacks: { title: (items) => label(items[0].parsed.x) } }, legend: { labels: { boxWidth: 14 } } }
    }
  });
}

export function depthChart(rows) {
  const ok = rows.filter((x) => x.feasible);
  return make('chart-depth', {
    data: { labels: ok.map((x) => x.activeDepthM.toFixed(2) + ' m'), datasets: [
      { type: 'bar', label: 'Land taken by the pond (m²)', data: ok.map((x) => x.footprintM2), backgroundColor: 'rgba(11,110,138,.6)', yAxisID: 'y' },
      { type: 'line', label: 'Storage used (m³)', data: ok.map((x) => x.requiredStorageM3), borderColor: '#9a5b00', yAxisID: 'y2', pointRadius: 3 }
    ] },
    options: {
      animation: false, maintainAspectRatio: false,
      scales: { x: { title: { display: true, text: 'Active depth to spillway crest' } },
        y: { beginAtZero: true, title: { display: true, text: 'm²' } },
        y2: { position: 'right', beginAtZero: true, grid: { drawOnChartArea: false }, title: { display: true, text: 'm³' } } },
      plugins: { legend: { labels: { boxWidth: 14 } } }
    }
  });
}

export function searchChart(r) {
  const d = r.design;
  if (d.outletType === 'twoStage' && d.stageOptions.length) {
    const v = d.stageOptions.filter((o) => o.valid);
    return make('chart-search', {
      type: 'line',
      data: { labels: v.map((o) => o.firstStageM.toFixed(2)), datasets: [
        { label: 'Floor width for the small storm (m)', data: v.map((o) => o.widthSmallM), borderColor: '#1d7a46', pointRadius: 3 },
        { label: 'Floor width for the design storm (m)', data: v.map((o) => o.widthDesignM), borderColor: '#b3261e', pointRadius: 3 },
        { label: 'Required (larger of the two)', data: v.map((o) => Math.max(o.widthSmallM, o.widthDesignM)), borderColor: '#0b6e8a', borderWidth: 3, pointRadius: 0 }
      ] },
      options: { animation: false, maintainAspectRatio: false,
        scales: { x: { title: { display: true, text: 'Height of the upper orifice above the floor (m)' } }, y: { title: { display: true, text: 'Floor width (m)' } } },
        plugins: { legend: { labels: { boxWidth: 14 } } } }
    });
  }
  const t = d.trials.filter((x) => x.maxStageM !== null);
  return make('chart-search', {
    type: 'scatter',
    data: { datasets: [
      { label: 'Trials that overflow the crest', data: t.filter((x) => !x.ok).map((x) => ({ x: x.floorWidthM, y: x.maxStageM })), backgroundColor: '#b3261e' },
      { label: 'Trials that pass', data: t.filter((x) => x.ok).map((x) => ({ x: x.floorWidthM, y: x.maxStageM })), backgroundColor: '#1d7a46' }
    ] },
    options: { animation: false, maintainAspectRatio: false,
      scales: { x: { type: 'logarithmic', title: { display: true, text: 'Floor width tried (m)' } }, y: { title: { display: true, text: 'Peak water level (m)' } } } }
  });
}

export { css };
