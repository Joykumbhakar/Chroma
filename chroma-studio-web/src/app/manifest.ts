import type { MetadataRoute } from 'next';
import { buildWebAppManifest } from '@/lib/studio/pwaConfig';

export default function manifest(): MetadataRoute.Manifest {
  return buildWebAppManifest();
}
