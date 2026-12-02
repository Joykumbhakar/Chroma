export interface WorkspaceVersionSnapshot {
  id: string;
  name: string;
  note: string;
  projectTitle: string;
  artboardCount: number;
  layerCount: number;
  createdAt: number;
  canvasJson: string;
}

export const VERSION_SNAPSHOTS_STORAGE_KEY = 'nexgen_studio_version_snapshots_v1';
export const MAX_VERSION_SNAPSHOTS = 24;

export function createVersionSnapshot(input: {
  name: string;
  note?: string;
  projectTitle: string;
  artboardCount: number;
  layerCount: number;
  canvasJson: string;
  now?: number;
  id?: string;
}): WorkspaceVersionSnapshot {
  const ts = input.now ?? Date.now();
  const trimmedName = input.name.trim() || `Checkpoint ${new Date(ts).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`;
  return {
    id: input.id ?? `snap_${ts}_${Math.random().toString(36).slice(2, 7)}`,
    name: trimmedName,
    note: (input.note ?? '').trim(),
    projectTitle: input.projectTitle.trim() || 'Untitled Studio',
    artboardCount: Math.max(0, Math.round(input.artboardCount)),
    layerCount: Math.max(0, Math.round(input.layerCount)),
    createdAt: ts,
    canvasJson: input.canvasJson,
  };
}

export function addVersionSnapshot(
  list: WorkspaceVersionSnapshot[],
  snapshot: WorkspaceVersionSnapshot,
  maxCount = MAX_VERSION_SNAPSHOTS
): WorkspaceVersionSnapshot[] {
  return [snapshot, ...list].slice(0, Math.max(1, maxCount));
}

export function deleteVersionSnapshot(
  list: WorkspaceVersionSnapshot[],
  id: string
): WorkspaceVersionSnapshot[] {
  return list.filter((item) => item.id !== id);
}

export function renameVersionSnapshot(
  list: WorkspaceVersionSnapshot[],
  id: string,
  nextName: string
): WorkspaceVersionSnapshot[] {
  const trimmed = nextName.trim();
  if (!trimmed) return list;
  return list.map((item) => (item.id === id ? { ...item, name: trimmed } : item));
}

export function filterVersionSnapshots(
  list: WorkspaceVersionSnapshot[],
  query: string
): WorkspaceVersionSnapshot[] {
  const q = query.trim().toLowerCase();
  if (!q) return list;
  return list.filter(
    (item) =>
      item.name.toLowerCase().includes(q) ||
      item.note.toLowerCase().includes(q) ||
      item.projectTitle.toLowerCase().includes(q)
  );
}

export function formatSnapshotTimestamp(createdAt: number, now = Date.now()): string {
  const diffSec = Math.max(0, Math.floor((now - createdAt) / 1000));
  if (diffSec < 45) return 'Just now';
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
  const d = new Date(createdAt);
  return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
}

export function parseStoredSnapshots(raw: string | null): WorkspaceVersionSnapshot[] {
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(
      (item): item is WorkspaceVersionSnapshot =>
        Boolean(item) &&
        typeof item.id === 'string' &&
        typeof item.name === 'string' &&
        typeof item.canvasJson === 'string' &&
        typeof item.createdAt === 'number'
    );
  } catch {
    return [];
  }
}
