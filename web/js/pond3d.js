// 3D view of the pond with Three.js. Renders only when something changes (no animation loop).
import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

let state = null;

function render() {
  if (state) state.renderer.render(state.scene, state.camera);
}

function basin(L, W, z, h0, h1) {
  // Frustum between depths h0 and h1 measured upwards from the floor; returns the side walls.
  const g = new THREE.BufferGeometry();
  const ring = (h) => {
    const a = L / 2 + z * h, b = W / 2 + z * h;
    return [[-a, h, -b], [a, h, -b], [a, h, b], [-a, h, b]];
  };
  const lo = ring(h0), hi = ring(h1), v = [];
  for (let i = 0; i < 4; i++) {
    const j = (i + 1) % 4;
    v.push(...lo[i], ...lo[j], ...hi[j], ...lo[i], ...hi[j], ...hi[i]);
  }
  g.setAttribute('position', new THREE.Float32BufferAttribute(v, 3));
  g.computeVertexNormals();
  return g;
}

export function showPond(el, r) {
  const p = r.design.pond, d = r.design;
  const L = p.floorLengthM, W = p.floorWidthM, z = p.sideSlope, H = p.bankDepthM;
  const hMax = d.routed ? d.routed.maxStageM : p.activeDepthM;
  if (!state) {
    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setPixelRatio(Math.min(2, window.devicePixelRatio || 1));
    el.appendChild(renderer.domElement);
    const camera = new THREE.PerspectiveCamera(40, 1, 0.1, 5000);
    const controls = new OrbitControls(camera, renderer.domElement);
    controls.addEventListener('change', render);
    state = { renderer, camera, controls, scene: null };
    new ResizeObserver(() => {
      const w = el.clientWidth, h = el.clientHeight;
      renderer.setSize(w, h, false);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      render();
    }).observe(el);
  }
  const scene = new THREE.Scene();
  const span0 = Math.max(L + 2 * z * H, W + 2 * z * H);
  const vex = Math.max(1, Math.min(5, 0.08 * span0 / H));   // vertical exaggeration so the depth shows
  const pond = new THREE.Group();
  pond.scale.set(1, vex, 1);
  scene.background = new THREE.Color(0xdfe9ef);
  scene.add(new THREE.HemisphereLight(0xffffff, 0x8a7a5a, 1.1));
  const sun = new THREE.DirectionalLight(0xffffff, 1.4);
  sun.position.set(-60, 120, 80);
  scene.add(sun);
  const TL = L + 2 * z * H, TW = W + 2 * z * H, margin = Math.max(TL, TW) * 0.35;
  // ground around the pond (a frame with a hole) at bank level
  const shape = new THREE.Shape();
  shape.moveTo(-TL / 2 - margin, -TW / 2 - margin); shape.lineTo(TL / 2 + margin, -TW / 2 - margin);
  shape.lineTo(TL / 2 + margin, TW / 2 + margin); shape.lineTo(-TL / 2 - margin, TW / 2 + margin);
  const hole = new THREE.Path();
  hole.moveTo(-TL / 2, -TW / 2); hole.lineTo(-TL / 2, TW / 2); hole.lineTo(TL / 2, TW / 2); hole.lineTo(TL / 2, -TW / 2);
  shape.holes.push(hole);
  const groundGeo = new THREE.ShapeGeometry(shape);
  groundGeo.rotateX(-Math.PI / 2);
  groundGeo.translate(0, H, 0);
  pond.add(new THREE.Mesh(groundGeo, new THREE.MeshLambertMaterial({ color: 0x9cbf6b, side: THREE.DoubleSide })));
  const earth = new THREE.MeshLambertMaterial({ color: 0xb59b6a, side: THREE.DoubleSide });
  pond.add(new THREE.Mesh(basin(L, W, z, 0, H), earth));
  const floor = new THREE.Mesh(new THREE.PlaneGeometry(L, W), new THREE.MeshLambertMaterial({ color: 0x8c7a55 }));
  floor.rotation.x = -Math.PI / 2;
  pond.add(floor);
  const wl = L + 2 * z * hMax, ww = W + 2 * z * hMax;
  const water = new THREE.Mesh(new THREE.PlaneGeometry(wl, ww),
    new THREE.MeshLambertMaterial({ color: 0x2f8fd0, transparent: true, opacity: 0.6 }));
  water.rotation.x = -Math.PI / 2;
  water.position.y = hMax;
  pond.add(water);
  // outlet structure: a dark box at the downstream end holding the orifices
  const box = new THREE.Mesh(new THREE.BoxGeometry(0.6, H, Math.max(1.2, d.orifice.widthM + 0.6)),
    new THREE.MeshLambertMaterial({ color: 0x2b3a4a }));
  box.position.set(L / 2 + z * H / 2, H / 2, 0);
  pond.add(box);
  scene.add(pond);
  state.scene = scene;
  el.dataset.vex = vex.toFixed(1);
  const span = Math.max(TL, TW);
  state.camera.position.set(-0.75 * span, 0.45 * span, 0.8 * span);
  state.controls.target.set(0, H * vex / 3, 0);
  state.controls.update();
  render();
}
