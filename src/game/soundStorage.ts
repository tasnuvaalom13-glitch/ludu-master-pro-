import type { SoundCategoryId } from './types';

const DB_NAME = 'ludo_master_pro_audio_db';
const STORE_NAME = 'custom_sounds';
const DB_VERSION = 1;

export interface StoredCustomAudio {
  category: SoundCategoryId;
  fileName: string;
  mimeType: string;
  data: ArrayBuffer;
  updatedAt: number;
}

function openAudioDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB unavailable'));
      return;
    }
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'category' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error ?? new Error('Failed to open audio database'));
  });
}

export async function saveCustomAudioFile(
  category: SoundCategoryId,
  file: File
): Promise<StoredCustomAudio> {
  const data = await file.arrayBuffer();
  const record: StoredCustomAudio = {
    category,
    fileName: file.name,
    mimeType: file.type || 'audio/wav',
    data,
    updatedAt: Date.now(),
  };

  const db = await openAudioDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).put(record);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error ?? new Error('Failed to store custom audio'));
  });
  db.close();
  return record;
}

export async function loadAllCustomAudioFiles(): Promise<
  Partial<Record<SoundCategoryId, StoredCustomAudio>>
> {
  try {
    const db = await openAudioDb();
    const records = await new Promise<StoredCustomAudio[]>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readonly');
      const req = tx.objectStore(STORE_NAME).getAll();
      req.onsuccess = () => resolve((req.result as StoredCustomAudio[]) ?? []);
      req.onerror = () => reject(req.error);
    });
    db.close();

    const map: Partial<Record<SoundCategoryId, StoredCustomAudio>> = {};
    for (const rec of records) {
      map[rec.category] = rec;
    }
    return map;
  } catch {
    return {};
  }
}

export async function deleteCustomAudioFile(category: SoundCategoryId): Promise<void> {
  try {
    const db = await openAudioDb();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite');
      tx.objectStore(STORE_NAME).delete(category);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
    db.close();
  } catch {
    // Ignore cleanup failures
  }
}
