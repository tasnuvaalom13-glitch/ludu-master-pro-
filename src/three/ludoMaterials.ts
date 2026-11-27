import * as THREE from 'three';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';
import type { PlayerColor } from '../game/types';

export function detectSoftwareWebGL(renderer: THREE.WebGLRenderer): boolean {
  try {
    const gl = renderer.getContext();
    const dbg = gl.getExtension('WEBGL_debug_renderer_info');
    if (dbg) {
      const str = String(gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) ?? '');
      return /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(str);
    }
  } catch {
    // Fallback if debug extension is unavailable
  }
  return false;
}

export function createStudioEnvironment(renderer: THREE.WebGLRenderer): {
  envTarget: THREE.WebGLRenderTarget;
  dispose: () => void;
} {
  const pmrem = new THREE.PMREMGenerator(renderer);
  pmrem.compileEquirectangularShader();
  const room = new RoomEnvironment();
  const envTarget = pmrem.fromScene(room, 0.04);
  room.dispose();
  pmrem.dispose();
  return {
    envTarget,
    dispose: () => envTarget.dispose(),
  };
}

function createWoodGrainTexture(maxAnisotropy: number): THREE.CanvasTexture {
  const canvas = document.createElement('canvas');
  canvas.width = 256;
  canvas.height = 256;
  const ctx = canvas.getContext('2d')!;
  ctx.fillStyle = '#0D2554';
  ctx.fillRect(0, 0, 256, 256);

  for (let i = 0; i < 64; i++) {
    const y = i * 4;
    ctx.fillStyle = i % 2 === 0 ? 'rgba(28, 78, 168, 0.18)' : 'rgba(6, 18, 46, 0.22)';
    ctx.fillRect(0, y, 256, 2);
  }
  for (let i = 0; i < 18; i++) {
    ctx.strokeStyle = 'rgba(147, 197, 253, 0.07)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(0, (i * 15) % 256);
    ctx.bezierCurveTo(85, (i * 15 + 6) % 256, 170, (i * 15 - 6) % 256, 256, (i * 15) % 256);
    ctx.stroke();
  }

  const tex = new THREE.CanvasTexture(canvas);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.repeat.set(2, 2);
  tex.anisotropy = Math.min(4, maxAnisotropy);
  return tex;
}

function createTileMarbleTexture(maxAnisotropy: number): THREE.CanvasTexture {
  const canvas = document.createElement('canvas');
  canvas.width = 128;
  canvas.height = 128;
  const ctx = canvas.getContext('2d')!;
  ctx.fillStyle = '#F4F6FB';
  ctx.fillRect(0, 0, 128, 128);

  const grad = ctx.createRadialGradient(64, 64, 8, 64, 64, 84);
  grad.addColorStop(0, 'rgba(255,255,255,0.6)');
  grad.addColorStop(1, 'rgba(203,213,225,0.28)');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, 128, 128);

  const tex = new THREE.CanvasTexture(canvas);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = Math.min(4, maxAnisotropy);
  return tex;
}

export interface LudoMaterialPack {
  chassisMat: THREE.MeshStandardMaterial;
  bevelRimMat: THREE.MeshStandardMaterial;
  brassMat: THREE.MeshStandardMaterial;
  whiteTileMat: THREE.MeshStandardMaterial;
  safeTileMat: THREE.MeshStandardMaterial;
  ivoryYardMat: THREE.MeshStandardMaterial;
  dieBodyMat: THREE.MeshPhysicalMaterial;
  diePipMat: THREE.MeshStandardMaterial;
  diePedestalMat: THREE.MeshStandardMaterial;
  goldStarMat: THREE.MeshStandardMaterial;
  whiteStarMat: THREE.MeshStandardMaterial;
  colorZoneMats: Record<PlayerColor, THREE.MeshStandardMaterial>;
  pawnBodyMats: Record<PlayerColor, THREE.MeshPhysicalMaterial>;
  pawnTrimMat: THREE.MeshStandardMaterial;
  textures: THREE.Texture[];
  dispose: () => void;
}

const ZONE_HEX: Record<PlayerColor, number> = {
  RED: 0xdc2626,
  GREEN: 0x16a34a,
  YELLOW: 0xeab308,
  BLUE: 0x2563eb,
};

const PAWN_HEX: Record<PlayerColor, number> = {
  RED: 0xef4444,
  GREEN: 0x22c55e,
  YELLOW: 0xfacc15,
  BLUE: 0x3b82f6,
};

export function createLudoMaterialPack(maxAnisotropy: number): LudoMaterialPack {
  const woodTex = createWoodGrainTexture(maxAnisotropy);
  const tileTex = createTileMarbleTexture(maxAnisotropy);

  const chassisMat = new THREE.MeshStandardMaterial({
    color: 0x12326f,
    map: woodTex,
    roughness: 0.42,
    metalness: 0.18,
  });

  const bevelRimMat = new THREE.MeshStandardMaterial({
    color: 0x091a40,
    roughness: 0.35,
    metalness: 0.35,
  });

  const brassMat = new THREE.MeshStandardMaterial({
    color: 0xf5b942,
    roughness: 0.24,
    metalness: 0.88,
  });

  const whiteTileMat = new THREE.MeshStandardMaterial({
    color: 0xf8fafc,
    map: tileTex,
    roughness: 0.38,
    metalness: 0.04,
  });

  const safeTileMat = new THREE.MeshStandardMaterial({
    color: 0xe2e8f0,
    map: tileTex,
    roughness: 0.32,
    metalness: 0.08,
  });

  const ivoryYardMat = new THREE.MeshStandardMaterial({
    color: 0xf8fafc,
    roughness: 0.44,
    metalness: 0.04,
  });

  const dieBodyMat = new THREE.MeshPhysicalMaterial({
    color: 0xfefefe,
    roughness: 0.16,
    metalness: 0.02,
    clearcoat: 0.9,
    clearcoatRoughness: 0.12,
  });

  const diePipMat = new THREE.MeshStandardMaterial({
    color: 0x0f172a,
    roughness: 0.35,
    metalness: 0.15,
  });

  const diePedestalMat = new THREE.MeshStandardMaterial({
    color: 0x10285e,
    roughness: 0.3,
    metalness: 0.45,
  });

  const goldStarMat = new THREE.MeshStandardMaterial({
    color: 0xf59e0b,
    roughness: 0.25,
    metalness: 0.72,
  });

  const whiteStarMat = new THREE.MeshStandardMaterial({
    color: 0xffffff,
    roughness: 0.3,
    metalness: 0.1,
  });

  const pawnTrimMat = new THREE.MeshStandardMaterial({
    color: 0xfde047,
    roughness: 0.22,
    metalness: 0.85,
  });

  const colorZoneMats = {
    RED: new THREE.MeshStandardMaterial({
      color: ZONE_HEX.RED,
      roughness: 0.36,
      metalness: 0.08,
    }),
    GREEN: new THREE.MeshStandardMaterial({
      color: ZONE_HEX.GREEN,
      roughness: 0.36,
      metalness: 0.08,
    }),
    YELLOW: new THREE.MeshStandardMaterial({
      color: ZONE_HEX.YELLOW,
      roughness: 0.34,
      metalness: 0.1,
    }),
    BLUE: new THREE.MeshStandardMaterial({
      color: ZONE_HEX.BLUE,
      roughness: 0.36,
      metalness: 0.08,
    }),
  };

  const pawnBodyMats = {
    RED: new THREE.MeshPhysicalMaterial({
      color: PAWN_HEX.RED,
      roughness: 0.15,
      metalness: 0.06,
      clearcoat: 1.0,
      clearcoatRoughness: 0.08,
    }),
    GREEN: new THREE.MeshPhysicalMaterial({
      color: PAWN_HEX.GREEN,
      roughness: 0.15,
      metalness: 0.06,
      clearcoat: 1.0,
      clearcoatRoughness: 0.08,
    }),
    YELLOW: new THREE.MeshPhysicalMaterial({
      color: PAWN_HEX.YELLOW,
      roughness: 0.15,
      metalness: 0.08,
      clearcoat: 1.0,
      clearcoatRoughness: 0.08,
    }),
    BLUE: new THREE.MeshPhysicalMaterial({
      color: PAWN_HEX.BLUE,
      roughness: 0.15,
      metalness: 0.06,
      clearcoat: 1.0,
      clearcoatRoughness: 0.08,
    }),
  };

  const allMaterials: THREE.Material[] = [
    chassisMat,
    bevelRimMat,
    brassMat,
    whiteTileMat,
    safeTileMat,
    ivoryYardMat,
    dieBodyMat,
    diePipMat,
    diePedestalMat,
    goldStarMat,
    whiteStarMat,
    pawnTrimMat,
    ...Object.values(colorZoneMats),
    ...Object.values(pawnBodyMats),
  ];

  const textures = [woodTex, tileTex];

  return {
    chassisMat,
    bevelRimMat,
    brassMat,
    whiteTileMat,
    safeTileMat,
    ivoryYardMat,
    dieBodyMat,
    diePipMat,
    diePedestalMat,
    goldStarMat,
    whiteStarMat,
    colorZoneMats,
    pawnBodyMats,
    pawnTrimMat,
    textures,
    dispose: () => {
      allMaterials.forEach((m) => m.dispose());
      textures.forEach((t) => t.dispose());
    },
  };
}
