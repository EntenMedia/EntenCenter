import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import path from 'path';
import {defineConfig} from 'vite';

export default defineConfig(() => {
  return {
    plugins: [react(), tailwindcss()],
    resolve: {
      alias: {
        '@': path.resolve(import.meta.dirname, '.'),
      },
    },
    server: {
      host: '0.0.0.0',
      port: 3000,
      allowedHosts: true as const,
      // HMR is disabled in AI Studio via DISABLE_HMR env var.
      // Do not modify—file watching is disabled to prevent flickering during agent edits.
      hmr: process.env.DISABLE_HMR !== 'true',
      // Disable file watching when DISABLE_HMR is true to save CPU during agent edits.
      watch: process.env.DISABLE_HMR === 'true' ? null : {},
    },
    build: {
      target: 'es2022',
      sourcemap: false,
      cssMinify: true,
      assetsInlineLimit: 4096,
      chunkSizeWarningLimit: 600,
      rolldownOptions: {
        output: {
          codeSplitting: {
            groups: [
              {
                name: 'vendor-react',
                test: /[\\/]node_modules[\\/](react|react-dom|scheduler)[\\/]/,
                priority: 30,
              },
              {
                name: 'vendor-firebase',
                test: /[\\/]node_modules[\\/](firebase|@firebase)[\\/]/,
                priority: 25,
              },
              {
                name: 'vendor-icons',
                test: /[\\/]node_modules[\\/]lucide-react[\\/]/,
                priority: 20,
              },
              {
                name: 'vendor-misc',
                test: /[\\/]node_modules[\\/](?!mp4box[\\/]|qrcode[\\/])/,
                priority: 15,
              },
              {
                name: 'view-library',
                test: /[\\/]src[\\/]components[\\/]MediaLibraryView\.tsx$/,
                priority: 12,
              },
              {
                name: 'lib-nas',
                test: /[\\/]src[\\/]lib[\\/](nasClient|fritzSessionHelper|userDatabaseSync|savedNasProfileStore|secureCredentialVault|networkRetry|preRestoreSnapshot)\.ts$/,
                priority: 11,
              },
              {
                name: 'lib-media',
                test: /[\\/]src[\\/]lib[\\/](internetMediaService|tmdbSecondaryMetadataFetcher|contentThemeAnalyzer|mediaGrouping|photoAlbums|audioEqualizer|mp4MseFallback|chromecast|musicLibrary|musicMix|coverImageCache|playerBottomBarMeta|watchTogetherClient|watchTrendStats|localLearning)\.ts$/,
                priority: 10,
              },
              {
                name: 'lib-ui',
                test: /[\\/]src[\\/]lib[\\/](?!googleDriveBackup\.ts$)(?!.*\.test\.ts$).+\.ts$/,
                priority: 9,
              },
            ],
          },
        },
      },
    },
  };
});
