import * as THREE from 'three';
import {
  COLOR_ORDER,
  HOME_COLUMN_COORDS,
  OUTER_TRACK_COORDS,
  STAR_TRACK_INDICES,
} from '../game/boardGeometry';
import type { PlayerColor } from '../game/types';
import type { LudoMaterialPack } from './ludoMaterials';

export const CELL_SIZE = 0.88;
export const BOARD_GRID_SPAN = 15 * CELL_SIZE; // 13.2
export const TILE_TOP_Y = 0.24;

export function boardCoordToWorld(row: number, col: number): { x: number; z: number } {
  const x = (col - 7) * CELL_SIZE;
  const z = (row - 7) * CELL_SIZE;
  return { x, z };
}

function createStarShape(outerR: number, innerR: number): THREE.Shape {
  const shape = new THREE.Shape();
  for (let i = 0; i < 10; i++) {
    const angle = (i * Math.PI) / 5 - Math.PI / 2;
    const r = i % 2 === 0 ? outerR : innerR;
    const x = Math.cos(angle) * r;
    const y = Math.sin(angle) * r;
    if (i === 0) shape.moveTo(x, y);
    else shape.lineTo(x, y);
  }
  shape.closePath();
  return shape;
}

function createRoundedRectShape(w: number, h: number, r: number): THREE.Shape {
  const shape = new THREE.Shape();
  const hw = w / 2;
  const hh = h / 2;
  shape.moveTo(-hw + r, -hh);
  shape.lineTo(hw - r, -hh);
  shape.quadraticCurveTo(hw, -hh, hw, -hh + r);
  shape.lineTo(hw, hh - r);
  shape.quadraticCurveTo(hw, hh, hw - r, hh);
  shape.lineTo(-hw + r, hh);
  shape.quadraticCurveTo(-hw, hh, -hw, hh - r);
  shape.lineTo(-hw, -hh + r);
  shape.quadraticCurveTo(-hw, -hh, -hw + r, -hh);
  return shape;
}

export interface Board3DBuild {
  group: THREE.Group;
  yardHighlights: Record<PlayerColor, THREE.Mesh>;
  crownMesh: THREE.Mesh;
  disposables: THREE.BufferGeometry[];
  extraMaterials: THREE.Material[];
}

export function buildLudoBoardGroup(mats: LudoMaterialPack): Board3DBuild {
  const group = new THREE.Group();
  const disposables: THREE.BufferGeometry[] = [];
  const extraMaterials: THREE.Material[] = [];

  // 1. Heavy 3D Chassis Pedestal + Blue Gaming Frame
  const baseGeo = new THREE.BoxGeometry(BOARD_GRID_SPAN + 1.5, 0.52, BOARD_GRID_SPAN + 1.5);
  disposables.push(baseGeo);
  const baseMesh = new THREE.Mesh(baseGeo, mats.bevelRimMat);
  baseMesh.position.y = -0.26;
  baseMesh.receiveShadow = true;
  baseMesh.castShadow = true;
  group.add(baseMesh);

  const deckGeo = new THREE.BoxGeometry(BOARD_GRID_SPAN + 0.85, 0.16, BOARD_GRID_SPAN + 0.85);
  disposables.push(deckGeo);
  const deckMesh = new THREE.Mesh(deckGeo, mats.chassisMat);
  deckMesh.position.y = 0.02;
  deckMesh.receiveShadow = true;
  group.add(deckMesh);

  // Brass corner guards on frame
  const cornerGeo = new THREE.BoxGeometry(0.6, 0.24, 0.6);
  disposables.push(cornerGeo);
  const halfFrame = (BOARD_GRID_SPAN + 1.15) / 2;
  for (const [cx, cz] of [
    [-halfFrame, -halfFrame],
    [halfFrame, -halfFrame],
    [halfFrame, halfFrame],
    [-halfFrame, halfFrame],
  ]) {
    const corner = new THREE.Mesh(cornerGeo, mats.brassMat);
    corner.position.set(cx, 0.04, cz);
    corner.castShadow = true;
    group.add(corner);
  }

  // 2. Beveled 3D Track Tile Geometry (shared across 52 outer + 20 home column tiles)
  const tileShape = createRoundedRectShape(CELL_SIZE * 0.91, CELL_SIZE * 0.91, 0.08);
  const tileGeo = new THREE.ExtrudeGeometry(tileShape, {
    depth: 0.11,
    bevelEnabled: true,
    bevelThickness: 0.02,
    bevelSize: 0.02,
    bevelSegments: 2,
  });
  tileGeo.rotateX(-Math.PI / 2);
  disposables.push(tileGeo);

  const starShape = createStarShape(0.24, 0.105);
  const starGeo = new THREE.ExtrudeGeometry(starShape, {
    depth: 0.028,
    bevelEnabled: true,
    bevelThickness: 0.008,
    bevelSize: 0.008,
    bevelSegments: 1,
  });
  starGeo.rotateX(-Math.PI / 2);
  disposables.push(starGeo);

  // 52 Outer Track Tiles
  OUTER_TRACK_COORDS.forEach((coord, idx) => {
    let mat = mats.whiteTileMat;
    let startColor: PlayerColor | null = null;
    if (idx === 0) {
      mat = mats.colorZoneMats.RED;
      startColor = 'RED';
    } else if (idx === 13) {
      mat = mats.colorZoneMats.GREEN;
      startColor = 'GREEN';
    } else if (idx === 26) {
      mat = mats.colorZoneMats.YELLOW;
      startColor = 'YELLOW';
    } else if (idx === 39) {
      mat = mats.colorZoneMats.BLUE;
      startColor = 'BLUE';
    } else if (STAR_TRACK_INDICES.has(idx)) {
      mat = mats.safeTileMat;
    }

    const pos = boardCoordToWorld(coord.row, coord.col);
    const tile = new THREE.Mesh(tileGeo, mat);
    tile.position.set(pos.x, 0.11, pos.z);
    tile.receiveShadow = true;
    tile.castShadow = true;
    group.add(tile);

    if (STAR_TRACK_INDICES.has(idx) || startColor) {
      const star = new THREE.Mesh(
        starGeo,
        startColor ? mats.whiteStarMat : mats.goldStarMat
      );
      star.position.set(pos.x, TILE_TOP_Y + 0.002, pos.z);
      star.receiveShadow = true;
      group.add(star);
    }
  });

  // 4 Colored Home Columns
  for (const color of COLOR_ORDER) {
    for (const coord of HOME_COLUMN_COORDS[color]) {
      const pos = boardCoordToWorld(coord.row, coord.col);
      const tile = new THREE.Mesh(tileGeo, mats.colorZoneMats[color]);
      tile.position.set(pos.x, 0.11, pos.z);
      tile.receiveShadow = true;
      tile.castShadow = true;
      group.add(tile);
    }
  }

  // 3. Four Raised 6x6 Corner Home Yards + Turn Glow Rings
  const yardSize = 6 * CELL_SIZE - 0.08;
  const yardBaseShape = createRoundedRectShape(yardSize, yardSize, 0.25);
  const yardBaseGeo = new THREE.ExtrudeGeometry(yardBaseShape, {
    depth: 0.15,
    bevelEnabled: true,
    bevelThickness: 0.025,
    bevelSize: 0.025,
    bevelSegments: 2,
  });
  yardBaseGeo.rotateX(-Math.PI / 2);
  disposables.push(yardBaseGeo);

  const innerYardShape = createRoundedRectShape(yardSize * 0.72, yardSize * 0.72, 0.22);
  const innerYardGeo = new THREE.ExtrudeGeometry(innerYardShape, {
    depth: 0.06,
    bevelEnabled: true,
    bevelThickness: 0.015,
    bevelSize: 0.015,
    bevelSegments: 2,
  });
  innerYardGeo.rotateX(-Math.PI / 2);
  disposables.push(innerYardGeo);

  const socketGeo = new THREE.CylinderGeometry(0.41, 0.45, 0.04, 24);
  disposables.push(socketGeo);

  const socketRingGeo = new THREE.TorusGeometry(0.43, 0.032, 10, 28);
  socketRingGeo.rotateX(Math.PI / 2);
  disposables.push(socketRingGeo);

  const yardGlowGeo = new THREE.RingGeometry(yardSize * 0.48, yardSize * 0.54, 4);
  yardGlowGeo.rotateX(-Math.PI / 2);
  yardGlowGeo.rotateY(Math.PI / 4);
  disposables.push(yardGlowGeo);

  const yardCenters: Record<PlayerColor, { row: number; col: number }> = {
    RED: { row: 2.5, col: 2.5 },
    GREEN: { row: 2.5, col: 11.5 },
    YELLOW: { row: 11.5, col: 11.5 },
    BLUE: { row: 11.5, col: 2.5 },
  };

  const yardSlotsOffset = [
    [-0.75, -0.75],
    [-0.75, 0.75],
    [0.75, -0.75],
    [0.75, 0.75],
  ];

  const yardHighlights = {} as Record<PlayerColor, THREE.Mesh>;

  for (const color of COLOR_ORDER) {
    const centerCoord = yardCenters[color];
    const centerPos = boardCoordToWorld(centerCoord.row, centerCoord.col);

    const yardBase = new THREE.Mesh(yardBaseGeo, mats.colorZoneMats[color]);
    yardBase.position.set(centerPos.x, 0.1, centerPos.z);
    yardBase.receiveShadow = true;
    yardBase.castShadow = true;
    group.add(yardBase);

    const innerYard = new THREE.Mesh(innerYardGeo, mats.ivoryYardMat);
    innerYard.position.set(centerPos.x, 0.25, centerPos.z);
    innerYard.receiveShadow = true;
    innerYard.castShadow = true;
    group.add(innerYard);

    for (const [dr, dc] of yardSlotsOffset) {
      const slotPos = boardCoordToWorld(centerCoord.row + dr, centerCoord.col + dc);
      const sock = new THREE.Mesh(socketGeo, mats.colorZoneMats[color]);
      sock.position.set(slotPos.x, 0.32, slotPos.z);
      sock.receiveShadow = true;
      group.add(sock);

      const trim = new THREE.Mesh(socketRingGeo, mats.brassMat);
      trim.position.set(slotPos.x, 0.34, slotPos.z);
      group.add(trim);
    }

    const glowMat = new THREE.MeshBasicMaterial({
      color: 0xfde047,
      transparent: true,
      opacity: 0,
      side: THREE.DoubleSide,
    });
    extraMaterials.push(glowMat);
    const glowMesh = new THREE.Mesh(yardGlowGeo, glowMat);
    glowMesh.position.set(centerPos.x, 0.285, centerPos.z);
    group.add(glowMesh);
    yardHighlights[color] = glowMesh;
  }

  // 4. Central 3x3 Home Crown Area (4 colored triangle wedges + central gold crown)
  const centerHalf = 1.5 * CELL_SIZE;
  const wedgeDirs: Array<{ color: PlayerColor; pts: [number, number][] }> = [
    { color: 'RED', pts: [[-centerHalf, -centerHalf], [-centerHalf, centerHalf], [0, 0]] },
    { color: 'GREEN', pts: [[-centerHalf, -centerHalf], [0, 0], [centerHalf, -centerHalf]] },
    { color: 'YELLOW', pts: [[centerHalf, -centerHalf], [0, 0], [centerHalf, centerHalf]] },
    { color: 'BLUE', pts: [[-centerHalf, centerHalf], [centerHalf, centerHalf], [0, 0]] },
  ];

  for (const wedge of wedgeDirs) {
    const s = new THREE.Shape();
    s.moveTo(wedge.pts[0][0], -wedge.pts[0][1]);
    s.lineTo(wedge.pts[1][0], -wedge.pts[1][1]);
    s.lineTo(wedge.pts[2][0], -wedge.pts[2][1]);
    s.closePath();
    const g = new THREE.ExtrudeGeometry(s, {
      depth: 0.14,
      bevelEnabled: true,
      bevelThickness: 0.015,
      bevelSize: 0.015,
      bevelSegments: 2,
    });
    g.rotateX(-Math.PI / 2);
    disposables.push(g);
    const mesh = new THREE.Mesh(g, mats.colorZoneMats[wedge.color]);
    mesh.position.set(0, 0.12, 0);
    mesh.receiveShadow = true;
    mesh.castShadow = true;
    group.add(mesh);
  }

  const centerHubGeo = new THREE.CylinderGeometry(0.42, 0.5, 0.12, 24);
  disposables.push(centerHubGeo);
  const centerHub = new THREE.Mesh(centerHubGeo, mats.ivoryYardMat);
  centerHub.position.set(0, 0.3, 0);
  centerHub.receiveShadow = true;
  group.add(centerHub);

  const crownGeo = new THREE.OctahedronGeometry(0.24, 0);
  disposables.push(crownGeo);
  const crownMesh = new THREE.Mesh(crownGeo, mats.brassMat);
  crownMesh.position.set(0, 0.54, 0);
  crownMesh.castShadow = true;
  group.add(crownMesh);

  return {
    group,
    yardHighlights,
    crownMesh,
    disposables,
    extraMaterials,
  };
}

export interface Pawn3DHandle {
  group: THREE.Group;
  hitMesh: THREE.Mesh;
  validRing: THREE.Mesh;
  smartRing: THREE.Mesh;
  disposables: THREE.BufferGeometry[];
  extraMaterials: THREE.Material[];
}

export function buildPawn3D(
  color: PlayerColor,
  tokenId: string,
  mats: LudoMaterialPack
): Pawn3DHandle {
  const group = new THREE.Group();
  const disposables: THREE.BufferGeometry[] = [];
  const extraMaterials: THREE.Material[] = [];

  // Lathe tiered chess-style pawn silhouette with bottom-center pivot (y = 0)
  const lathePoints = [
    new THREE.Vector2(0.0, 0.0),
    new THREE.Vector2(0.27, 0.0),
    new THREE.Vector2(0.27, 0.06),
    new THREE.Vector2(0.22, 0.1),
    new THREE.Vector2(0.14, 0.28),
    new THREE.Vector2(0.11, 0.44),
    new THREE.Vector2(0.17, 0.47),
    new THREE.Vector2(0.09, 0.51),
    new THREE.Vector2(0.0, 0.52),
  ];
  const bodyGeo = new THREE.LatheGeometry(lathePoints, 24);
  disposables.push(bodyGeo);
  const bodyMesh = new THREE.Mesh(bodyGeo, mats.pawnBodyMats[color]);
  bodyMesh.castShadow = true;
  bodyMesh.receiveShadow = true;
  bodyMesh.userData.tokenId = tokenId;
  group.add(bodyMesh);

  // Metallic gold collar ring
  const collarGeo = new THREE.TorusGeometry(0.145, 0.025, 10, 24);
  collarGeo.rotateX(Math.PI / 2);
  disposables.push(collarGeo);
  const collarMesh = new THREE.Mesh(collarGeo, mats.pawnTrimMat);
  collarMesh.position.y = 0.465;
  collarMesh.castShadow = true;
  collarMesh.userData.tokenId = tokenId;
  group.add(collarMesh);

  // Glossy spherical head
  const headGeo = new THREE.SphereGeometry(0.165, 22, 18);
  disposables.push(headGeo);
  const headMesh = new THREE.Mesh(headGeo, mats.pawnBodyMats[color]);
  headMesh.position.y = 0.62;
  headMesh.castShadow = true;
  headMesh.receiveShadow = true;
  headMesh.userData.tokenId = tokenId;
  group.add(headMesh);

  // Crown finial pip
  const finialGeo = new THREE.SphereGeometry(0.048, 12, 10);
  disposables.push(finialGeo);
  const finialMesh = new THREE.Mesh(finialGeo, mats.pawnTrimMat);
  finialMesh.position.y = 0.79;
  finialMesh.userData.tokenId = tokenId;
  group.add(finialMesh);

  // Invisible wider cylinder for generous mobile tap raycasting
  const hitGeo = new THREE.CylinderGeometry(0.36, 0.36, 0.9, 12);
  disposables.push(hitGeo);
  const hitMat = new THREE.MeshBasicMaterial({
    transparent: true,
    opacity: 0,
    depthWrite: false,
  });
  extraMaterials.push(hitMat);
  const hitMesh = new THREE.Mesh(hitGeo, hitMat);
  hitMesh.position.y = 0.45;
  hitMesh.userData.tokenId = tokenId;
  group.add(hitMesh);

  // Valid move highlight ring
  const validRingGeo = new THREE.RingGeometry(0.3, 0.39, 28);
  validRingGeo.rotateX(-Math.PI / 2);
  disposables.push(validRingGeo);
  const validRingMat = new THREE.MeshBasicMaterial({
    color: 0xffffff,
    transparent: true,
    opacity: 0,
    side: THREE.DoubleSide,
  });
  extraMaterials.push(validRingMat);
  const validRing = new THREE.Mesh(validRingGeo, validRingMat);
  validRing.position.y = 0.025;
  group.add(validRing);

  // Smart Move golden recommendation halo
  const smartRingGeo = new THREE.TorusGeometry(0.39, 0.036, 10, 32);
  smartRingGeo.rotateX(Math.PI / 2);
  disposables.push(smartRingGeo);
  const smartRingMat = new THREE.MeshBasicMaterial({
    color: 0xfacc15,
    transparent: true,
    opacity: 0,
  });
  extraMaterials.push(smartRingMat);
  const smartRing = new THREE.Mesh(smartRingGeo, smartRingMat);
  smartRing.position.y = 0.045;
  group.add(smartRing);

  return {
    group,
    hitMesh,
    validRing,
    smartRing,
    disposables,
    extraMaterials,
  };
}

export interface Die3DHandle {
  root: THREE.Group;
  cubePivot: THREE.Group;
  pedestalHitMesh: THREE.Mesh;
  pedestalRing: THREE.Mesh;
  disposables: THREE.BufferGeometry[];
  extraMaterials: THREE.Material[];
}

/**
 * Exact Euler rotations placing pip face 1..6 facing straight up (+Y).
 */
export const DIE_FACE_ROTATIONS: Record<number, THREE.Euler> = {
  1: new THREE.Euler(0, 0, 0),
  2: new THREE.Euler(-Math.PI / 2, 0, 0),
  3: new THREE.Euler(0, 0, Math.PI / 2),
  4: new THREE.Euler(0, 0, -Math.PI / 2),
  5: new THREE.Euler(Math.PI / 2, 0, 0),
  6: new THREE.Euler(Math.PI, 0, 0),
};

export function buildDie3D(mats: LudoMaterialPack): Die3DHandle {
  const root = new THREE.Group();
  const cubePivot = new THREE.Group();
  const disposables: THREE.BufferGeometry[] = [];
  const extraMaterials: THREE.Material[] = [];

  // Pedestal base next to the board
  const pedGeo = new THREE.CylinderGeometry(1.05, 1.2, 0.34, 32);
  disposables.push(pedGeo);
  const pedMesh = new THREE.Mesh(pedGeo, mats.diePedestalMat);
  pedMesh.position.y = 0.17;
  pedMesh.receiveShadow = true;
  pedMesh.castShadow = true;
  pedMesh.userData.isDie = true;
  root.add(pedMesh);

  const ringGeo = new THREE.TorusGeometry(1.02, 0.055, 12, 36);
  ringGeo.rotateX(Math.PI / 2);
  disposables.push(ringGeo);
  const ringMat = new THREE.MeshBasicMaterial({ color: 0x38bdf8 });
  extraMaterials.push(ringMat);
  const pedestalRing = new THREE.Mesh(ringGeo, ringMat);
  pedestalRing.position.y = 0.35;
  pedestalRing.userData.isDie = true;
  root.add(pedestalRing);

  const hitGeo = new THREE.CylinderGeometry(1.35, 1.35, 1.7, 16);
  disposables.push(hitGeo);
  const hitMat = new THREE.MeshBasicMaterial({
    transparent: true,
    opacity: 0,
    depthWrite: false,
  });
  extraMaterials.push(hitMat);
  const pedestalHitMesh = new THREE.Mesh(hitGeo, hitMat);
  pedestalHitMesh.position.y = 0.85;
  pedestalHitMesh.userData.isDie = true;
  root.add(pedestalHitMesh);

  // Rounded extruded cube centered at (0,0,0) inside cubePivot
  const half = 0.44;
  const roundedShape = createRoundedRectShape(half * 2, half * 2, 0.14);
  const cubeGeo = new THREE.ExtrudeGeometry(roundedShape, {
    depth: half * 1.68,
    bevelEnabled: true,
    bevelThickness: 0.11,
    bevelSize: 0.1,
    bevelSegments: 3,
  });
  cubeGeo.center();
  disposables.push(cubeGeo);

  const cubeMesh = new THREE.Mesh(cubeGeo, mats.dieBodyMat);
  cubeMesh.castShadow = true;
  cubeMesh.receiveShadow = true;
  cubeMesh.userData.isDie = true;
  cubePivot.add(cubeMesh);

  // Pips on all 6 faces
  const pipGeo = new THREE.SphereGeometry(0.085, 12, 10);
  pipGeo.scale(1, 0.35, 1);
  disposables.push(pipGeo);

  const d = 0.27;
  const faceSurface = 0.535;
  const addPips = (
    coords: Array<[number, number]>,
    normal: 'top' | 'bottom' | 'front' | 'back' | 'right' | 'left'
  ) => {
    for (const [u, v] of coords) {
      const pip = new THREE.Mesh(pipGeo, mats.diePipMat);
      if (normal === 'top') {
        pip.position.set(u * d, faceSurface, v * d);
      } else if (normal === 'bottom') {
        pip.position.set(u * d, -faceSurface, v * d);
      } else if (normal === 'front') {
        pip.rotation.x = Math.PI / 2;
        pip.position.set(u * d, v * d, faceSurface);
      } else if (normal === 'back') {
        pip.rotation.x = Math.PI / 2;
        pip.position.set(u * d, v * d, -faceSurface);
      } else if (normal === 'right') {
        pip.rotation.z = Math.PI / 2;
        pip.position.set(faceSurface, u * d, v * d);
      } else {
        pip.rotation.z = Math.PI / 2;
        pip.position.set(-faceSurface, u * d, v * d);
      }
      pip.userData.isDie = true;
      cubePivot.add(pip);
    }
  };

  addPips([[0, 0]], 'top'); // 1
  addPips([[-1, -1], [1, 1]], 'front'); // 2
  addPips([[-1, -1], [0, 0], [1, 1]], 'right'); // 3
  addPips([[-1, -1], [1, -1], [-1, 1], [1, 1]], 'left'); // 4
  addPips([[-1, -1], [1, -1], [0, 0], [-1, 1], [1, 1]], 'back'); // 5
  addPips([[-1, -1], [1, -1], [-1, 0], [1, 0], [-1, 1], [1, 1]], 'bottom'); // 6

  cubePivot.position.y = 0.88;
  root.add(cubePivot);

  return {
    root,
    cubePivot,
    pedestalHitMesh,
    pedestalRing,
    disposables,
    extraMaterials,
  };
}
