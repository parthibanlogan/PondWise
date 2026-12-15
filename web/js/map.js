// Land-cover map of the lab grid with hillshading, the site square and its outlet.
export const WORLD_COVER = {
  10: ['Tree cover', '#006400'], 20: ['Shrubland', '#ffbb22'], 30: ['Grassland', '#ffff4c'],
  40: ['Cropland', '#f096ff'], 50: ['Built-up', '#fa0000'], 60: ['Bare / sparse vegetation', '#b4b4b4'],
  70: ['Snow and ice', '#f0f0f0'], 80: ['Permanent water', '#0064c8'], 90: ['Herbaceous wetland', '#0096a0'],
  95: ['Mangroves', '#00cf75'], 100: ['Moss and lichen', '#fae6a0']
};
const SCALE = 3;

function rgb(hex) {
  return [parseInt(hex.slice(1, 3), 16), parseInt(hex.slice(3, 5), 16), parseInt(hex.slice(5, 7), 16)];
}

export class SiteMap {
  constructor(canvas, hud, grid, onPick) {
    this.canvas = canvas;
    this.hud = hud;
    this.g = grid;
    this.onPick = onPick;
    this.site = null;
    this.result = null;
    canvas.width = grid.cols * SCALE;
    canvas.height = grid.rows * SCALE;
    this.base = this.drawBase();
    canvas.addEventListener('click', (e) => {
      const c = this.cellAt(e);
      if (c) onPick(c.row, c.col);
    });
    canvas.addEventListener('mousemove', (e) => this.hover(this.cellAt(e)));
    canvas.addEventListener('mouseleave', () => this.hover(null));
  }

  cellAt(e) {
    const r = this.canvas.getBoundingClientRect();
    const col = Math.floor((e.clientX - r.left) / r.width * this.g.cols);
    const row = Math.floor((e.clientY - r.top) / r.height * this.g.rows);
    return row >= 0 && col >= 0 && row < this.g.rows && col < this.g.cols ? { row, col } : null;
  }

  lat(row) { return this.g.north - (row + 0.5) * this.g.cellDeg; }
  lon(col) { return this.g.west + (col + 0.5) * this.g.cellDeg; }

  drawBase() {
    const g = this.g, W = g.cols * SCALE, H = g.rows * SCALE;
    const off = document.createElement('canvas');
    off.width = W; off.height = H;
    const ctx = off.getContext('2d');
    const img = ctx.createImageData(W, H);
    const z = (r, c) => g.elevation[Math.min(g.rows - 1, Math.max(0, r)) * g.cols + Math.min(g.cols - 1, Math.max(0, c))];
    const az = (360 - 315 + 90) * Math.PI / 180, alt = 45 * Math.PI / 180; // sun in the north-west (ESRI convention)
    for (let r = 0; r < g.rows; r++) {
      for (let c = 0; c < g.cols; c++) {
        const dzdx = (z(r, c + 1) - z(r, c - 1)) / (2 * g.cellSizeX);
        const dzdy = (z(r + 1, c) - z(r - 1, c)) / (2 * g.cellSizeY);
        const slope = Math.atan(1.5 * Math.hypot(dzdx, dzdy));
        const aspect = Math.atan2(dzdy, -dzdx);
        let shade = Math.sin(alt) * Math.cos(slope) + Math.cos(alt) * Math.sin(slope) * Math.cos(az - aspect);
        shade = 0.55 + 0.6 * Math.max(0, shade);
        const col = rgb((WORLD_COVER[g.landCover[r * g.cols + c]] || ['', '#808080'])[1]);
        for (let y = 0; y < SCALE; y++) {
          for (let x = 0; x < SCALE; x++) {
            const i = ((r * SCALE + y) * W + c * SCALE + x) * 4;
            img.data[i] = Math.min(255, col[0] * shade);
            img.data[i + 1] = Math.min(255, col[1] * shade);
            img.data[i + 2] = Math.min(255, col[2] * shade);
            img.data[i + 3] = 255;
          }
        }
      }
    }
    ctx.putImageData(img, 0, 0);
    return off;
  }

  /** site = {row, col, size}; result = site object of the last design (outlet and far cell) or null. */
  draw(site, result) {
    this.site = site;
    this.result = result;
    const ctx = this.canvas.getContext('2d');
    ctx.drawImage(this.base, 0, 0);
    const s = SCALE;
    ctx.lineWidth = 3;
    ctx.strokeStyle = '#ffffff';
    ctx.strokeRect(site.col * s, site.row * s, site.size * s, site.size * s);
    ctx.lineWidth = 1.5;
    ctx.strokeStyle = '#0f2c59';
    ctx.strokeRect(site.col * s - 2, site.row * s - 2, site.size * s + 4, site.size * s + 4);
    if (result && result.row === site.row && result.col === site.col && result.size === site.size) {
      const ox = (result.outletCol + 0.5) * s, oy = (result.outletRow + 0.5) * s;
      const fx = (result.farCol + 0.5) * s, fy = (result.farRow + 0.5) * s;
      ctx.setLineDash([4, 3]);
      ctx.strokeStyle = '#ffffff';
      ctx.beginPath(); ctx.moveTo(fx, fy); ctx.lineTo(ox, oy); ctx.stroke();
      ctx.setLineDash([]);
      ctx.fillStyle = '#ffffff';
      ctx.beginPath(); ctx.arc(ox, oy, 5, 0, 2 * Math.PI); ctx.fill();
      ctx.fillStyle = '#0b6e8a';
      ctx.beginPath(); ctx.arc(ox, oy, 2.5, 0, 2 * Math.PI); ctx.fill();
    }
    this.hover(null);
  }

  hover(cell) {
    const g = this.g;
    if (!cell) {
      if (this.site) {
        const n = this.site.size, area = n * n * g.cellSizeX * g.cellSizeY / 1e4;
        this.hud.textContent = 'Site ' + n + ' x ' + n + ' cells, ' + area.toFixed(1) + ' ha, centre '
          + this.lat(this.site.row + (n - 1) / 2).toFixed(4) + ' N, ' + this.lon(this.site.col + (n - 1) / 2).toFixed(4) + ' E';
      }
      return;
    }
    const i = cell.row * g.cols + cell.col;
    const lc = WORLD_COVER[g.landCover[i]] || ['unknown'];
    this.hud.textContent = this.lat(cell.row).toFixed(4) + ' N, ' + this.lon(cell.col).toFixed(4) + ' E: '
      + lc[0] + ', ' + g.elevation[i].toFixed(1) + ' m';
  }
}

export function legendHtml() {
  const used = [10, 20, 30, 40, 50, 60, 80];
  return used.map((k) => '<span><i style="background:' + WORLD_COVER[k][1] + '"></i>' + WORLD_COVER[k][0] + '</span>').join('');
}
