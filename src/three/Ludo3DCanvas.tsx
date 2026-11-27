import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { getTokenBoardCoord, COLOR_META } from '../game/boardGeometry';
import type {
  GameState,
  GraphicsQuality,
  PlayerColor,
} from '../game/types';
import {
  BOARD_GRID_SPAN,
  DIE_FACE_ROTATIONS,
  TILE_TOP_Y,
  boardCoordToWorld,
  buildDie3D,
  buildLudoBoardGroup,
  buildPawn3D,
  type Pawn3DHandle,
} from './ludo3DAssets';
import {
  createLudoMaterialPack,
  createStudioEnvironment,
  detectSoftwareWebGL,
} from './ludoMaterials';
import { LudoFallbackBoard } from './LudoFallbackBoard';

export type CameraPreset = 'PORTRAIT' | 'ISOMETRIC' | 'TOPDOWN';

interface Ludo3DCanvasProps {
  gameState: GameState;
  hopProgressOverride: Record<string, number>;
  rolling: boolean;
  canRoll: boolean;
  animatingTokenId: string | null;
  graphicsQuality: GraphicsQuality;
  animationsEnabled: boolean;
  smartMoveEnabled: boolean;
  cameraPreset: CameraPreset;
  celebrationActive: boolean;
  onSelectToken: (tokenId: string) => void;
  onRollDice: () => void;
}

const CAMERA_PRESETS: Record<
  CameraPreset,
  { radius: number; polar: number; azimuth: number; targetZ: number }
> = {
  PORTRAIT: { radius: 22.8, polar: 0.62, azimuth: 0, targetZ: 0.55 },
  ISOMETRIC: { radius: 23.4, polar: 0.72, azimuth: 0.52, targetZ: 0.35 },
  TOPDOWN: { radius: 21.8, polar: 0.16, azimuth: 0, targetZ: 0.4 },
};

function probeWebGLSupport(): { supported: boolean; isSoftware: boolean } {
  try {
    const probeCanvas = document.createElement('canvas');
    const gl =
      probeCanvas.getContext('webgl2') || probeCanvas.getContext('webgl');
    if (!gl) return { supported: false, isSoftware: true };
    const ext = gl.getExtension('WEBGL_debug_renderer_info');
    const param = ext ? ext.UNMASKED_RENDERER_WEBGL : gl.RENDERER;
    const gpu = String(gl.getParameter(param) ?? '');
    gl.getExtension('WEBGL_lose_context')?.loseContext();
    return {
      supported: true,
      isSoftware: /SwiftShader|llvmpipe|softpipe|Software|Basic Render/i.test(gpu),
    };
  } catch {
    return { supported: false, isSoftware: true };
  }
}

export const Ludo3DCanvas: React.FC<Ludo3DCanvasProps> = ({
  gameState,
  hopProgressOverride,
  rolling,
  canRoll,
  animatingTokenId,
  graphicsQuality,
  animationsEnabled,
  smartMoveEnabled,
  cameraPreset,
  celebrationActive,
  onSelectToken,
  onRollDice,
}) => {
  const mountRef = useRef<HTMLDivElement | null>(null);
  const [webglFailed, setWebglFailed] = useState(false);

  // Mutable refs so React prop changes never recreate the WebGL context
  const stateRef = useRef(gameState);
  stateRef.current = gameState;
  const hopRef = useRef(hopProgressOverride);
  hopRef.current = hopProgressOverride;
  const rollingRef = useRef(rolling);
  rollingRef.current = rolling;
  const canRollRef = useRef(canRoll);
  canRollRef.current = canRoll;
  const animTokenRef = useRef(animatingTokenId);
  animTokenRef.current = animatingTokenId;
  const qualityRef = useRef(graphicsQuality);
  qualityRef.current = graphicsQuality;
  const animEnabledRef = useRef(animationsEnabled);
  animEnabledRef.current = animationsEnabled;
  const smartMoveRef = useRef(smartMoveEnabled);
  smartMoveRef.current = smartMoveEnabled;
  const presetRef = useRef(cameraPreset);
  presetRef.current = cameraPreset;
  const celebrationRef = useRef(celebrationActive);
  celebrationRef.current = celebrationActive;
  const onSelectTokenRef = useRef(onSelectToken);
  onSelectTokenRef.current = onSelectToken;
  const onRollDiceRef = useRef(onRollDice);
  onRollDiceRef.current = onRollDice;

  useEffect(() => {
    const container = mountRef.current;
    if (!container) return;

    const probe = probeWebGLSupport();
    if (!probe.supported) {
      setWebglFailed(true);
      return;
    }

    let renderer: THREE.WebGLRenderer;
    try {
      renderer = new THREE.WebGLRenderer({
        antialias: !probe.isSoftware && qualityRef.current !== 'LOW',
        powerPreference: 'high-performance',
        alpha: false,
      });
    } catch {
      setWebglFailed(true);
      return;
    }

    const isSoftwareGl = probe.isSoftware || detectSoftwareWebGL(renderer);
    const maxAnisotropy = isSoftwareGl
      ? 1
      : renderer.capabilities.getMaxAnisotropy();

    const applyQualitySettings = (q: GraphicsQuality) => {
      const cap = isSoftwareGl ? 1 : q === 'HIGH' ? 2 : q === 'MEDIUM' ? 1.5 : 1;
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, cap));
      renderer.shadowMap.enabled = !isSoftwareGl && q !== 'LOW';
    };

    const width = Math.max(240, container.clientWidth);
    const height = Math.max(240, container.clientHeight);

    applyQualitySettings(qualityRef.current);
    renderer.setSize(width, height);
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.1;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;

    container.appendChild(renderer.domElement);
    renderer.domElement.style.width = '100%';
    renderer.domElement.style.height = '100%';
    renderer.domElement.style.display = 'block';
    renderer.domElement.style.touchAction = 'none';

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0x061433);
    scene.fog = new THREE.FogExp2(0x061433, 0.012);

    const env = createStudioEnvironment(renderer);
    scene.environment = env.envTarget.texture;

    const camera = new THREE.PerspectiveCamera(44, width / height, 0.1, 120);
    const initialCam = CAMERA_PRESETS[presetRef.current];
    let camAzimuth = initialCam.azimuth;
    let camPolar = initialCam.polar;
    let camRadius = initialCam.radius;
    let camTargetZ = initialCam.targetZ;

    // Lighting rig: warm key + cool hemisphere + subtle rim
    const hemiLight = new THREE.HemisphereLight(0x93c5fd, 0x0b1f4a, 0.9);
    scene.add(hemiLight);

    const keyLight = new THREE.DirectionalLight(0xfff4d6, 2.15);
    keyLight.position.set(8.5, 16, 9.5);
    keyLight.castShadow = !isSoftwareGl && qualityRef.current !== 'LOW';
    keyLight.shadow.mapSize.set(1024, 1024);
    keyLight.shadow.camera.near = 2;
    keyLight.shadow.camera.far = 38;
    const sc = 10.0;
    keyLight.shadow.camera.left = -sc;
    keyLight.shadow.camera.right = sc;
    keyLight.shadow.camera.top = sc;
    keyLight.shadow.camera.bottom = -sc;
    keyLight.shadow.bias = -0.0008;
    scene.add(keyLight);

    const rimLight = new THREE.DirectionalLight(0x38bdf8, 0.8);
    rimLight.position.set(-10, 7, -11);
    scene.add(rimLight);

    // Arena tabletop ground disc
    const tableGeo = new THREE.CylinderGeometry(16, 17, 0.4, 48);
    const tableMat = new THREE.MeshStandardMaterial({
      color: 0x071a42,
      roughness: 0.72,
      metalness: 0.18,
    });
    const tableMesh = new THREE.Mesh(tableGeo, tableMat);
    tableMesh.position.y = -0.72;
    tableMesh.receiveShadow = true;
    scene.add(tableMesh);

    const materials = createLudoMaterialPack(maxAnisotropy);
    const board = buildLudoBoardGroup(materials);
    scene.add(board.group);

    // 3D Die pedestal positioned cleanly in front of board within camera bounds
    const die = buildDie3D(materials);
    die.root.position.set(0, 0, BOARD_GRID_SPAN * 0.5 + 1.55);
    scene.add(die.root);

    // Create 16 3D Pawns (4 per color)
    const pawns = new Map<string, Pawn3DHandle>();
    const currentPositions = new Map<string, THREE.Vector3>();
    const interactiveMeshes: THREE.Object3D[] = [die.pedestalHitMesh];

    (['RED', 'GREEN', 'YELLOW', 'BLUE'] as PlayerColor[]).forEach((color) => {
      for (let i = 0; i < 4; i++) {
        const id = `${color}_${i}`;
        const pawn = buildPawn3D(color, id, materials);
        pawns.set(id, pawn);
        currentPositions.set(id, new THREE.Vector3(0, 0.35, 0));
        interactiveMeshes.push(pawn.hitMesh);
        scene.add(pawn.group);
      }
    });

    // 3D Confetti Celebration Pool (120 instanced confetti chips)
    const CONFETTI_COUNT = 120;
    const confettiGeo = new THREE.BoxGeometry(0.18, 0.04, 0.11);
    const confettiMat = new THREE.MeshStandardMaterial({
      roughness: 0.35,
      metalness: 0.4,
    });
    const confettiMesh = new THREE.InstancedMesh(
      confettiGeo,
      confettiMat,
      CONFETTI_COUNT
    );
    confettiMesh.visible = false;
    confettiMesh.frustumCulled = false;
    scene.add(confettiMesh);

    const confettiColors = [0xef4444, 0x22c55e, 0xfacc15, 0x3b82f6, 0xf59e0b, 0x38bdf8];
    const tmpColor = new THREE.Color();
    const confettiState = Array.from({ length: CONFETTI_COUNT }, (_, idx) => {
      tmpColor.setHex(confettiColors[idx % confettiColors.length]);
      confettiMesh.setColorAt(idx, tmpColor);
      return {
        x: (Math.random() - 0.5) * 10,
        y: 3 + Math.random() * 6,
        z: (Math.random() - 0.5) * 10,
        vy: -(1.2 + Math.random() * 1.6),
        rx: Math.random() * Math.PI,
        ry: Math.random() * Math.PI,
        spin: 2 + Math.random() * 4,
      };
    });
    if (confettiMesh.instanceColor) confettiMesh.instanceColor.needsUpdate = true;

    // Pre-allocated scratch vectors/matrices (zero allocations inside render loop)
    const _dummy = new THREE.Object3D();
    const _targetPos = new THREE.Vector3();
    const _dieTargetQuat = new THREE.Quaternion();
    const _raycaster = new THREE.Raycaster();
    const _pointerNdc = new THREE.Vector2();

    // Pointer orbit & raycast interaction state
    let isDragging = false;
    let pointerDownPos = { x: 0, y: 0 };
    let prevPointerPos = { x: 0, y: 0 };
    let dragDistance = 0;
    let userOrbitOffset = 0;

    const updatePointerNdc = (clientX: number, clientY: number) => {
      const rect = renderer.domElement.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) return;
      _pointerNdc.x = ((clientX - rect.left) / rect.width) * 2 - 1;
      _pointerNdc.y = -((clientY - rect.top) / rect.height) * 2 + 1;
    };

    const pickObject = (clientX: number, clientY: number) => {
      updatePointerNdc(clientX, clientY);
      _raycaster.setFromCamera(_pointerNdc, camera);
      const hits = _raycaster.intersectObjects(interactiveMeshes, false);
      return hits.length > 0 ? hits[0].object : null;
    };

    const onPointerDown = (e: PointerEvent) => {
      isDragging = true;
      dragDistance = 0;
      pointerDownPos = { x: e.clientX, y: e.clientY };
      prevPointerPos = { x: e.clientX, y: e.clientY };
    };

    const onPointerMove = (e: PointerEvent) => {
      if (isDragging) {
        const dx = e.clientX - prevPointerPos.x;
        prevPointerPos = { x: e.clientX, y: e.clientY };
        dragDistance += Math.hypot(
          e.clientX - pointerDownPos.x,
          e.clientY - pointerDownPos.y
        );
        userOrbitOffset = THREE.MathUtils.clamp(
          userOrbitOffset - dx * 0.0055,
          -0.95,
          0.95
        );
        return;
      }

      const hit = pickObject(e.clientX, e.clientY);
      const state = stateRef.current;
      const activePlayer = state.players[state.currentTurnIndex];
      let clickable = false;
      if (hit?.userData.isDie && canRollRef.current) {
        clickable = true;
      } else if (
        hit?.userData.tokenId &&
        !activePlayer.isComputer &&
        state.turnPhase === 'WAITING_MOVE' &&
        state.validTokenIds.includes(hit.userData.tokenId) &&
        !animTokenRef.current
      ) {
        clickable = true;
      }
      renderer.domElement.style.cursor = clickable ? 'pointer' : 'grab';
    };

    const onPointerUp = (e: PointerEvent) => {
      if (!isDragging) return;
      isDragging = false;

      if (dragDistance < 14) {
        const hit = pickObject(e.clientX, e.clientY);
        if (!hit) return;

        if (hit.userData.isDie && canRollRef.current) {
          onRollDiceRef.current();
          return;
        }

        const tokenId = hit.userData.tokenId as string | undefined;
        if (tokenId) {
          const state = stateRef.current;
          const activePlayer = state.players[state.currentTurnIndex];
          if (
            !activePlayer.isComputer &&
            state.turnPhase === 'WAITING_MOVE' &&
            state.validTokenIds.includes(tokenId) &&
            !animTokenRef.current
          ) {
            onSelectTokenRef.current(tokenId);
          }
        }
      }
    };

    renderer.domElement.addEventListener('pointerdown', onPointerDown);
    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerup', onPointerUp);

    // ResizeObserver for crisp layout across desktop & portrait mobile
    const handleResize = () => {
      const w = Math.max(1, container.clientWidth);
      const h = Math.max(1, container.clientHeight);
      camera.aspect = w / h;
      const aspectBonus = camera.aspect < 0.9 ? (0.9 - camera.aspect) * 14 : 0;
      camera.userData.aspectRadiusOffset = aspectBonus;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };
    handleResize();
    const ro = new ResizeObserver(handleResize);
    ro.observe(container);

    // Precompile shaders once on GPU backends
    if (!isSoftwareGl) {
      renderer.compile(scene, camera);
    }

    let disposed = false;
    let contextLost = false;
    let rafId = 0;
    let timerId = 0;
    let lastQuality = qualityRef.current;
    let lastTime = performance.now();

    const onContextLost = (ev: Event) => {
      ev.preventDefault();
      contextLost = true;
      setWebglFailed(true);
    };
    const onContextRestored = () => {
      contextLost = false;
      setWebglFailed(false);
    };
    renderer.domElement.addEventListener('webglcontextlost', onContextLost);
    renderer.domElement.addEventListener('webglcontextrestored', onContextRestored);

    const scheduleNextSoftwareFrame = (cb: () => void) => {
      const gl = renderer.getContext() as WebGL2RenderingContext;
      if (typeof gl.fenceSync === 'function') {
        const sync = gl.fenceSync(gl.SYNC_GPU_COMMANDS_COMPLETE, 0);
        gl.flush();
        const poll = () => {
          if (disposed) return;
          const state = sync && gl.getSyncParameter(sync, gl.SYNC_STATUS);
          if (state === gl.UNSIGNALED) {
            timerId = window.setTimeout(poll, 6);
          } else {
            if (sync) gl.deleteSync(sync);
            timerId = window.setTimeout(cb, 45);
          }
        };
        timerId = window.setTimeout(poll, 6);
      } else {
        timerId = window.setTimeout(cb, 45);
      }
    };

    const updateScene = (now: number) => {
      const dt = Math.min(0.05, Math.max(0.001, (now - lastTime) / 1000));
      lastTime = now;

      if (lastQuality !== qualityRef.current) {
        lastQuality = qualityRef.current;
        applyQualitySettings(lastQuality);
      }

      const state = stateRef.current;
      const activePlayer = state.players[state.currentTurnIndex];
      const activeColors = new Set(state.players.map((p) => p.color));
      const animOn = animEnabledRef.current;
      const pulse = 0.5 + 0.5 * Math.sin(now * 0.006);

      // Update camera smoothly toward active preset + subtle orbit offset
      const preset = CAMERA_PRESETS[presetRef.current];
      const desiredRadius =
        preset.radius + ((camera.userData.aspectRadiusOffset as number) || 0);
      const lerpAlpha = animOn ? 1 - Math.exp(-7 * dt) : 1;
      camAzimuth = THREE.MathUtils.lerp(
        camAzimuth,
        preset.azimuth + userOrbitOffset,
        lerpAlpha
      );
      camPolar = THREE.MathUtils.lerp(camPolar, preset.polar, lerpAlpha);
      camRadius = THREE.MathUtils.lerp(camRadius, desiredRadius, lerpAlpha);
      camTargetZ = THREE.MathUtils.lerp(camTargetZ, preset.targetZ, lerpAlpha);

      camera.position.set(
        Math.sin(camPolar) * Math.sin(camAzimuth) * camRadius,
        Math.cos(camPolar) * camRadius,
        Math.sin(camPolar) * Math.cos(camAzimuth) * camRadius + camTargetZ
      );
      camera.lookAt(0, 0.25, camTargetZ);

      // Rotate center crown gently
      board.crownMesh.rotation.y += dt * (animOn ? 0.9 : 0);

      // Highlight active player's home yard
      (['RED', 'GREEN', 'YELLOW', 'BLUE'] as PlayerColor[]).forEach((c) => {
        const hl = board.yardHighlights[c];
        const mat = hl.material as THREE.MeshBasicMaterial;
        mat.opacity = c === activePlayer.color ? 0.35 + pulse * 0.35 : 0;
      });

      // Compute token cell clusters so stacked tokens spread cleanly in 3D
      const activeTokenCoords = new Map<
        string,
        { row: number; col: number; progress: number; color: PlayerColor }
      >();
      const cellMap = new Map<string, string[]>();

      for (const color of ['RED', 'GREEN', 'YELLOW', 'BLUE'] as PlayerColor[]) {
        if (!activeColors.has(color)) continue;
        for (const t of state.tokens[color]) {
          const effProg = hopRef.current[t.id] ?? t.progress;
          const coord = getTokenBoardCoord(color, t.slotIndex, effProg);
          activeTokenCoords.set(t.id, {
            row: coord.row,
            col: coord.col,
            progress: effProg,
            color,
          });
          const key = `${coord.row.toFixed(2)},${coord.col.toFixed(2)}`;
          const list = cellMap.get(key) ?? [];
          list.push(t.id);
          cellMap.set(key, list);
        }
      }

      // Position & animate each 3D pawn
      pawns.forEach((pawn, id) => {
        const info = activeTokenCoords.get(id);
        if (!info) {
          pawn.group.visible = false;
          return;
        }
        pawn.group.visible = true;

        const key = `${info.row.toFixed(2)},${info.col.toFixed(2)}`;
        const group = cellMap.get(key) ?? [id];
        const idxInGroup = group.indexOf(id);
        const worldPos = boardCoordToWorld(info.row, info.col);

        let ox = 0;
        let oz = 0;
        let scale = 1;
        if (group.length > 1) {
          const angle = (idxInGroup / group.length) * Math.PI * 2;
          const spread = group.length === 2 ? 0.19 : 0.23;
          ox = Math.cos(angle) * spread;
          oz = Math.sin(angle) * spread;
          scale = 0.84;
        }

        const baseHeight = info.progress < 0 ? 0.34 : TILE_TOP_Y + 0.01;
        _targetPos.set(worldPos.x + ox, baseHeight, worldPos.z + oz);

        const curPos = currentPositions.get(id)!;
        const moveAlpha = animOn ? 1 - Math.exp(-18 * dt) : 1;
        const dist = curPos.distanceTo(_targetPos);
        curPos.lerp(_targetPos, moveAlpha);

        const hopLift =
          animOn && dist > 0.04 ? Math.min(0.42, dist * 0.55) : 0;

        const isValid =
          !activePlayer.isComputer &&
          state.turnPhase === 'WAITING_MOVE' &&
          state.validTokenIds.includes(id) &&
          !animTokenRef.current;
        const isRecommended =
          isValid &&
          smartMoveRef.current &&
          state.recommendedTokenId === id;

        const hoverLift = isValid && animOn ? 0.07 + pulse * 0.06 : 0;
        pawn.group.position.set(curPos.x, curPos.y + hopLift + hoverLift, curPos.z);
        pawn.group.scale.setScalar(isRecommended ? scale * 1.09 : scale);

        const validMat = pawn.validRing.material as THREE.MeshBasicMaterial;
        validMat.opacity = isValid ? 0.45 + pulse * 0.45 : 0;

        const smartMat = pawn.smartRing.material as THREE.MeshBasicMaterial;
        smartMat.opacity = isRecommended ? 0.85 : 0;
        if (isRecommended) {
          pawn.smartRing.scale.setScalar(1 + pulse * 0.14);
        }
      });

      // Animate 3D Die
      const activeRingMat = die.pedestalRing.material as THREE.MeshBasicMaterial;
      activeRingMat.color.set(COLOR_META[activePlayer.color].primary);

      if (rollingRef.current) {
        if (animOn) {
          die.cubePivot.rotation.x += dt * 13.5;
          die.cubePivot.rotation.y += dt * 16.0;
          die.cubePivot.rotation.z += dt * 9.5;
          die.cubePivot.position.y = 1.05 + Math.abs(Math.sin(now * 0.014)) * 0.48;
        }
      } else {
        const val = state.diceValue ?? 1;
        const targetEuler = DIE_FACE_ROTATIONS[val] ?? DIE_FACE_ROTATIONS[1];
        _dieTargetQuat.setFromEuler(targetEuler);
        const dieAlpha = animOn ? 1 - Math.exp(-16 * dt) : 1;
        die.cubePivot.quaternion.slerp(_dieTargetQuat, dieAlpha);
        const bob = canRollRef.current && animOn ? 0.06 * Math.sin(now * 0.005) : 0;
        die.cubePivot.position.y = THREE.MathUtils.lerp(
          die.cubePivot.position.y,
          0.88 + bob,
          dieAlpha
        );
      }

      // 3D Confetti Celebration
      confettiMesh.visible = celebrationRef.current && animOn;
      if (confettiMesh.visible) {
        for (let i = 0; i < CONFETTI_COUNT; i++) {
          const p = confettiState[i];
          p.y += p.vy * dt;
          p.rx += p.spin * dt;
          p.ry += p.spin * 0.7 * dt;
          if (p.y < 0.2) {
            p.y = 7.5 + Math.random() * 2.5;
            p.x = (Math.random() - 0.5) * 10;
            p.z = (Math.random() - 0.5) * 10;
          }
          _dummy.position.set(p.x, p.y, p.z);
          _dummy.rotation.set(p.rx, p.ry, 0);
          _dummy.updateMatrix();
          confettiMesh.setMatrixAt(i, _dummy.matrix);
        }
        confettiMesh.instanceMatrix.needsUpdate = true;
      }
    };

    const renderFrame = (now: number) => {
      if (disposed) return;
      updateScene(now);

      if (!contextLost) {
        renderer.render(scene, camera);
      }

      if (isSoftwareGl) {
        scheduleNextSoftwareFrame(() => {
          if (!disposed) rafId = requestAnimationFrame(renderFrame);
        });
      } else {
        rafId = requestAnimationFrame(renderFrame);
      }
    };

    // Draw first frame immediately so board appears on initial paint
    updateScene(performance.now());
    renderer.render(scene, camera);
    rafId = requestAnimationFrame(renderFrame);

    return () => {
      disposed = true;
      window.clearTimeout(timerId);
      cancelAnimationFrame(rafId);
      ro.disconnect();
      renderer.domElement.removeEventListener('pointerdown', onPointerDown);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerup', onPointerUp);
      renderer.domElement.removeEventListener('webglcontextlost', onContextLost);
      renderer.domElement.removeEventListener(
        'webglcontextrestored',
        onContextRestored
      );

      board.disposables.forEach((g) => g.dispose());
      board.extraMaterials.forEach((m) => m.dispose());
      die.disposables.forEach((g) => g.dispose());
      die.extraMaterials.forEach((m) => m.dispose());
      pawns.forEach((p) => {
        p.disposables.forEach((g) => g.dispose());
        p.extraMaterials.forEach((m) => m.dispose());
      });
      tableGeo.dispose();
      tableMat.dispose();
      confettiGeo.dispose();
      confettiMat.dispose();
      materials.dispose();
      env.dispose();
      renderer.dispose();
      if (renderer.domElement.parentNode === container) {
        container.removeChild(renderer.domElement);
      }
    };
  }, []);

  if (webglFailed) {
    return (
      <div className="absolute inset-0 w-full h-full p-2 flex items-center justify-center">
        <LudoFallbackBoard
          gameState={gameState}
          hopProgressOverride={hopProgressOverride}
          animatingTokenId={animatingTokenId}
          smartMoveEnabled={smartMoveEnabled}
          onSelectToken={onSelectToken}
        />
      </div>
    );
  }

  return (
    <div
      ref={mountRef}
      className="absolute inset-0 w-full h-full select-none"
      aria-label="3D Ludo Game Board"
    />
  );
};
