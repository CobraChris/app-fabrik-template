import { readFileSync, appendFileSync, lstatSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

export const REQUEST = 'requests/fahrcockpit-release.json';
export const SOURCE_REF = 'refs/heads/feature/fahrcockpit-blitzer-bridge';
export const GOOGLE_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v21-google-first-fallback';
export const GOOGLE_V22_SOURCE_REF =
    'refs/heads/fix/fahrcockpit-v22-keyboard-insets-layout';
export const GOOGLE_V23_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v23-destinations-places-ui';
// Independently reviewed and successfully tested Google-only v23 candidate.
// Any source change requires a new separate security review and release approval.
export const GOOGLE_V23_APPROVED_SHA = '151c382a6afad6890500c8be5d6b8bf2cb8f3f1a';
export const GOOGLE_V24_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v24-compact-navigation-ui';
// Explicit security review, pinned source: all changes require new review.
export const GOOGLE_V24_APPROVED_SHA = '61c73d12778f42d7481eef8a5eeabe7f2bf477a3';
export const GOOGLE_V25_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed source only; any post-CI edit needs a new review/approval.
export const GOOGLE_V25_APPROVED_SHA = 'e915f6dfdb49af1a2ac3d77219e723716a82bbed';
export const GOOGLE_V26_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Security-reviewed v26 source, exact commit after PR #88; no floating ref permitted.
export const GOOGLE_V26_APPROVED_SHA = '10d490addbdf1dbbb9933b58ead8faf3599eab2b';
export const GOOGLE_V27_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed compact UX source; further changes need separate approval.
export const GOOGLE_V27_APPROVED_SHA = 'c0b89ecc7ae7a0c9c68d1d9270ee79c97c23c913';
export const GOOGLE_V28_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Draft placeholder: must be updated to exact source-merge SHA after PR #97.
export const GOOGLE_V28_APPROVED_SHA = '950438faf31298dfabb94cb6b79fc50ca88825f3';
export const GOOGLE_V29_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed v29 quick-fuel and GPS fallback source; no floating refs.
export const GOOGLE_V29_APPROVED_SHA = '88d7cd8b60dea038505c20ef4b61130dbaee3e56';
export const GOOGLE_V31_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Reviewed v31 Saphe diagnostic source after PR #106, never floating.
export const GOOGLE_V31_APPROVED_SHA = 'cd3823114ca5c6a780c450bf2b8bbbcc13cf6e98';
export const GOOGLE_V32_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact v32 candidate SHA; never resolve a floating branch tip for release.
export const GOOGLE_V32_APPROVED_SHA = '9210adcf150d926dcd5505c3c5366c640ab4e9c9';
export const GOOGLE_V33_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exactly the reviewed and merged Google-only v33 source; no floating ref.
export const GOOGLE_V33_APPROVED_SHA = 'ce02953faeeaf0cb308196794d306c94c1dd2537';
export const GOOGLE_V34_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed and merged Google-only v34 source. Never resolve a floating ref.
export const GOOGLE_V34_APPROVED_SHA = '45d80902a08daa320890ddb36306debed64c71f4';
export const GOOGLE_V35_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed and merged v35 source, never resolve a floating branch.
export const GOOGLE_V35_APPROVED_SHA = '2072adbfeecab262c5fd356299a507779a09f41b';
export const GOOGLE_V36_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Reviewed v36 fuel guard, cached-price display; provider auto-polling stays disabled.
export const GOOGLE_V36_APPROVED_SHA = '0ed2862aa7379f8aaccc86d99ce288627ecaf877';
export const GOOGLE_V37_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Source PR #126, parked-car GPS and large unknown-type Saphe safety overlay.
// This gate does not authorize any automatic Tankerkoenig API polling.
export const GOOGLE_V37_APPROVED_SHA = '14ee53d42f8a3602287f6c327e3121f14fb606b9';
export const GOOGLE_V38_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Exact reviewed v38 compact landscape ETA source; no extra route requests.
// Do not activate automatic Tankerkoenig polling or Google Places Billing.
export const GOOGLE_V38_APPROVED_SHA = 'fef22d8ed7fda86262a0efa47ffca9fd072b075f';
export const GOOGLE_V40_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Reviewed complete v40 source INCLUDING v39 GPS/fuel corrections.
// Automatic Tankerkoenig requests remain prohibited by provider guard.
export const GOOGLE_V40_APPROVED_SHA = 'd911684220fed5460cbaf7c7ba1e936149e55613';
export const GOOGLE_V41_SOURCE_REF =
    'refs/heads/feature/fahrcockpit-v25-saphe-notification-probe';
// Reviewed v41: compact Saphe header + consent-based, read-only Android GATT,
// debounced fail-closed hardware state. No Bluetooth scanning/connection.
export const GOOGLE_V41_APPROVED_SHA = 'bccd53c221085e0ea9397761499271975dcc2fe2';
// v42: exact tested stability candidate; this draft must not be merged before release approval.
export const GOOGLE_V42_SOURCE_REF = 'refs/heads/fix/fahrcockpit-v42-driving-stability';
export const GOOGLE_V42_APPROVED_SHA = '2c0204111cb8f43497cf3715ba51515b99ec1bc0';
// v43 exact tested layout candidate; merge only after explicit release approval.
export const GOOGLE_V43_SOURCE_REF = 'refs/heads/feature/fahrcockpit-v43-collapsible-cockpit';
export const GOOGLE_V43_APPROVED_SHA = 'faa731fd73a91fed89c3329da93dbd74259d08c9';
// v44 candidate: draft only; merge requires successful exact-source CI and explicit user approval.
export const GOOGLE_V44_SOURCE_REF = 'refs/heads/fix/fahrcockpit-v44-sdk-lifecycle';
export const GOOGLE_V44_APPROVED_SHA = '53dc464f2e5ca08e8977c00dc016b6080333a8a9';
// v45 draft: merge only after exact-source CI and explicit user approval.
export const GOOGLE_V45_SOURCE_REF = 'refs/heads/fix/fahrcockpit-v45-navsdk-791';
export const GOOGLE_V45_APPROVED_SHA = 'a107f830bf1250fada11969a0fe02bacd23272ca';
// v46 candidate: merge only after exact-source CI and explicit user approval.
export const GOOGLE_V46_SOURCE_REF = 'refs/heads/feature/fahrcockpit-v46-radio-keys';
export const GOOGLE_V46_APPROVED_SHA = '404f0c17e0bca4b6e89e65df41326bf8932e272d';
// v47 candidate: merge only after exact-source CI and explicit user approval.
export const GOOGLE_V47_SOURCE_REF = 'refs/heads/fix/fahrcockpit-v47-navsdk-810';
export const GOOGLE_V47_APPROVED_SHA = 'ca3a43b56af94ec8ba2af80f6c10421cab98e979';
// v48 candidate: only after exact-source emulator, build/security checks and user approval.
export const GOOGLE_V48_SOURCE_REF = 'refs/heads/fix/fahrcockpit-v48-radio-diagnosis-ux';
export const GOOGLE_V48_APPROVED_SHA = 'cfcf7b586214cba4a156d743f7e9923ec93a28d5';

export function validateRequest(r) {
  if (!r || Array.isArray(r) || typeof r !== 'object') throw Error('Not an object');
  const legacy = r.schema === 1;
  const integrated = r.schema === 2;
  const keys = integrated
    ? ['expected_version_code','intent','request_id','schema','source_sha','variant']
    : ['expected_version_code','intent','request_id','schema','source_sha'];
  if ((!legacy && !integrated) ||
      Object.keys(r).sort().join(',') !== keys.join(','))
    throw Error('Unexpected release request keys');
  if (r.intent !== 'fahrcockpit-signed-beta' ||
      typeof r.request_id !== 'string' ||
      !/^[0-9]{4}-[0-9]{2}-[0-9]{2}-[a-z0-9-]{3,60}$/.test(r.request_id))
    throw Error('Unexpected request identity');
  if (typeof r.source_sha !== 'string' || !/^[a-f0-9]{40}$/.test(r.source_sha))
    throw Error('Invalid source SHA');
  if (!Number.isSafeInteger(r.expected_version_code) ||
      r.expected_version_code < 1 || r.expected_version_code > 2100000000)
    throw Error('Invalid version');
  if (legacy) {
    if (r.expected_version_code > 20)
      throw Error('Versions 21+ require explicit Google-only release schema');
    return { sha:r.source_sha, code:r.expected_version_code };
  }
  if (r.variant !== 'google-sdk-only' ||
      r.expected_version_code < 21 || r.expected_version_code > 48)
    throw Error('Google-only release must explicitly exclude OSM and preview; v23+ requires new review');
  if (r.expected_version_code === 22 &&
      r.request_id !== '2026-11-13-fahrcockpit-v22-google-only')
    throw Error('Unapproved v22 release request identity');
  if (r.expected_version_code === 23 &&
      (r.request_id !== '2026-11-14-fahrcockpit-v23-google-only' ||
       r.source_sha !== GOOGLE_V23_APPROVED_SHA))
    throw Error('Unapproved v23 release identity or reviewed source SHA');
  if (r.expected_version_code === 24 &&
      (r.request_id !== '2026-11-15-fahrcockpit-v24-google-only' ||
       r.source_sha !== GOOGLE_V24_APPROVED_SHA))
    throw Error('Unapproved v24 release identity or reviewed source SHA');
  if (r.expected_version_code === 25 &&
      (r.request_id !== '2026-11-16-fahrcockpit-v25-google-only' ||
       r.source_sha !== GOOGLE_V25_APPROVED_SHA))
    throw Error('Unapproved v25 release identity or reviewed source SHA');
  if (r.expected_version_code === 26 &&
      (r.request_id !== '2026-11-16-fahrcockpit-v26-unified-favorites' ||
       r.source_sha !== GOOGLE_V26_APPROVED_SHA))
    throw Error('Unapproved v26 release identity or reviewed source SHA');
  if (r.expected_version_code === 27 &&
      (r.request_id !== '2026-11-17-fahrcockpit-v27-compact-ux' ||
       r.source_sha !== GOOGLE_V27_APPROVED_SHA))
    throw Error('Unapproved v27 release identity or reviewed source SHA');
  if (r.expected_version_code === 28 &&
      (r.request_id !== '2026-11-17-fahrcockpit-v28-fuel-map-prices' ||
       r.source_sha !== GOOGLE_V28_APPROVED_SHA))
    throw Error('Unapproved v28 release identity or reviewed source SHA');
  if (r.expected_version_code === 29 &&
      (r.request_id !== '2026-11-17-fahrcockpit-v29-quick-fuel-controls' ||
       r.source_sha !== GOOGLE_V29_APPROVED_SHA))
    throw Error('Unapproved v29 release identity or reviewed source SHA');
  if (r.expected_version_code === 30)
    throw Error('Unapproved v30 release (separate auto-fuel draft)');
  if (r.expected_version_code === 31 &&
      (r.request_id !== '2026-11-18-fahrcockpit-v31-saphe-diagnostics' ||
       r.source_sha !== GOOGLE_V31_APPROVED_SHA))
    throw Error('Unapproved v31 release identity or reviewed source SHA');
  if (r.expected_version_code === 32 &&
      (r.request_id !== '2026-11-18-fahrcockpit-v32-safety-banner-retry1' ||
       r.source_sha !== GOOGLE_V32_APPROVED_SHA))
    throw Error('Unapproved v32 release identity or reviewed source SHA');
  if (r.expected_version_code === 33 &&
      (r.request_id !== '2026-11-21-fahrcockpit-v33-safety-speed' ||
       r.source_sha !== GOOGLE_V33_APPROVED_SHA))
    throw Error('Unapproved v33 release identity or reviewed source SHA');
  if (r.expected_version_code === 34 &&
      (r.request_id !== '2026-11-21-fahrcockpit-v34-one-speed-no-billing-dialog' ||
       r.source_sha !== GOOGLE_V34_APPROVED_SHA))
    throw Error('Unapproved v34 release identity or reviewed source SHA');
  if (r.expected_version_code === 35 &&
      (r.request_id !== '2026-11-22-fahrcockpit-v35-complete-ux-updater-options' ||
       r.source_sha !== GOOGLE_V35_APPROVED_SHA))
    throw Error('Unapproved v35 release identity or reviewed source SHA');
  if (r.expected_version_code === 36 &&
      (r.request_id !== '2026-11-22-fahrcockpit-v36-fuel-guard-offline-no-auto' ||
       r.source_sha !== GOOGLE_V36_APPROVED_SHA))
    throw Error('Unapproved v36 release identity or source SHA');
  if (r.expected_version_code === 37 &&
      (r.request_id !== '2026-11-25-fahrcockpit-v37-parking-saphe-large-safety' ||
       r.source_sha !== GOOGLE_V37_APPROVED_SHA))
    throw Error('Unapproved v37 release identity or source SHA');
  if (r.expected_version_code === 38 &&
      (r.request_id !== '2026-11-25-fahrcockpit-v38-compact-landscape-eta' ||
       r.source_sha !== GOOGLE_V38_APPROVED_SHA))
    throw Error('Unapproved v38 release identity or source SHA');
  if (r.expected_version_code === 39)
    throw Error('Unapproved separate v39 release; v40 includes these reviewed fixes');
  if (r.expected_version_code === 40 &&
      (r.request_id !== '2026-11-26-fahrcockpit-v40-route-favorites-nearby' ||
       r.source_sha !== GOOGLE_V40_APPROVED_SHA))
    throw Error('Unapproved v40 release identity or source SHA');
  if (r.expected_version_code === 41 &&
      (r.request_id !== '2026-11-27-fahrcockpit-v41-compact-saphe-ble-gatt' ||
       r.source_sha !== GOOGLE_V41_APPROVED_SHA))
    throw Error('Unapproved v41 release identity or source SHA');
  if (r.expected_version_code === 42 &&
      (r.request_id !== '2026-11-30-fahrcockpit-v42-driving-stability' ||
       r.source_sha !== GOOGLE_V42_APPROVED_SHA))
    throw Error('Unapproved v42 release identity or source SHA');
  if (r.expected_version_code === 43 &&
      (r.request_id !== '2026-11-30-fahrcockpit-v43-compact-layout' ||
       r.source_sha !== GOOGLE_V43_APPROVED_SHA))
    throw Error('Unapproved v43 release identity or source SHA');
  if (r.expected_version_code === 44 &&
      (r.request_id !== '2026-11-30-fahrcockpit-v44-sdk-lifecycle' ||
       r.source_sha !== GOOGLE_V44_APPROVED_SHA))
    throw Error('Unapproved v44 release identity or source SHA');
  if (r.expected_version_code === 45 &&
      (r.request_id !== '2026-12-01-fahrcockpit-v45-navsdk-791' ||
       r.source_sha !== GOOGLE_V45_APPROVED_SHA))
    throw Error('Unapproved v45 release identity or source SHA');
  if (r.expected_version_code === 46 &&
      (r.request_id !== '2026-12-01-fahrcockpit-v46-radio-keys' ||
       r.source_sha !== GOOGLE_V46_APPROVED_SHA))
    throw Error('Unapproved v46 release identity or source SHA');
  if (r.expected_version_code === 47 &&
      (r.request_id !== '2026-12-02-fahrcockpit-v47-navsdk-810' ||
       r.source_sha !== GOOGLE_V47_APPROVED_SHA))
    throw Error('Unapproved v47 release identity or source SHA');
  if (r.expected_version_code === 48 &&
      (r.request_id !== '2026-12-02-fahrcockpit-v48-radio-diagnosis-ux' ||
       r.source_sha !== GOOGLE_V48_APPROVED_SHA))
    throw Error('Unapproved v48 release identity or source SHA');
  return { sha:r.source_sha, code:r.expected_version_code,
    variant:r.variant };
}

export function validateEvent(env) {
  if (env.GITHUB_REPOSITORY !== 'CobraChris/app-fabrik-template' ||
      env.GITHUB_ACTOR !== 'CobraChris' || env.GITHUB_REF !== 'refs/heads/main' ||
      env.GITHUB_EVENT_NAME !== 'push') throw Error('Unauthorized release');
}
export function validatePush(before, after, changed) {
  if (!/^[a-f0-9]{40}$/.test(before) || !/^[a-f0-9]{40}$/.test(after) ||
      changed.trim() !== REQUEST) throw Error('Untrusted push content');
}
export function sourceRefFor(variant, code = 21) {
  if (variant !== 'google-sdk-only') return SOURCE_REF;
  if (code === 21) return GOOGLE_SOURCE_REF;
  if (code === 22) return GOOGLE_V22_SOURCE_REF;
  if (code === 23) return GOOGLE_V23_SOURCE_REF;
  if (code === 24) return GOOGLE_V24_SOURCE_REF;
  if (code === 25) return GOOGLE_V25_SOURCE_REF;
  if (code === 26) return GOOGLE_V26_SOURCE_REF;
  if (code === 27) return GOOGLE_V27_SOURCE_REF;
  if (code === 28) return GOOGLE_V28_SOURCE_REF;
  if (code === 29) return GOOGLE_V29_SOURCE_REF;
  if (code === 31) return GOOGLE_V31_SOURCE_REF;
  if (code === 32) return GOOGLE_V32_SOURCE_REF;
  if (code === 33) return GOOGLE_V33_SOURCE_REF;
  if (code === 34) return GOOGLE_V34_SOURCE_REF;
  if (code === 35) return GOOGLE_V35_SOURCE_REF;
  if (code === 36) return GOOGLE_V36_SOURCE_REF;
  if (code === 37) return GOOGLE_V37_SOURCE_REF;
  if (code === 38) return GOOGLE_V38_SOURCE_REF;
  if (code === 40) return GOOGLE_V40_SOURCE_REF;
  if (code === 41) return GOOGLE_V41_SOURCE_REF;
  if (code === 42) return GOOGLE_V42_SOURCE_REF;
  if (code === 43) return GOOGLE_V43_SOURCE_REF;
  if (code === 44) return GOOGLE_V44_SOURCE_REF;
  if (code === 45) return GOOGLE_V45_SOURCE_REF;
  if (code === 46) return GOOGLE_V46_SOURCE_REF;
  if (code === 47) return GOOGLE_V47_SOURCE_REF;
  if (code === 48) return GOOGLE_V48_SOURCE_REF;
  throw Error('Unapproved Google-only release version');
}
export function validateSource(sha, remote, variant = 'legacy', code = 21) {
  const ref = sourceRefFor(variant, code);
  if (remote.trim() !== sha + '\t' + ref) throw Error('Source HEAD changed');
}

function run() {
  validateEvent(process.env);
  const stat=lstatSync(REQUEST);
  if (!stat.isFile() || stat.isSymbolicLink()) throw Error('Unsafe request file');
  const {sha,code,variant}=validateRequest(JSON.parse(readFileSync(REQUEST,'utf8')));
  validatePush(process.env.REQUEST_BEFORE||'',process.env.GITHUB_SHA||'',
      execFileSync('git',['diff','--name-only',process.env.REQUEST_BEFORE,
          process.env.GITHUB_SHA],{encoding:'utf8',timeout:10000}));
  const verifiedBranch = sourceRefFor(variant,code);
  validateSource(sha,execFileSync('git',['ls-remote','origin',verifiedBranch],
      {encoding:'utf8',timeout:20000}),variant,code);
  if (!process.env.GITHUB_OUTPUT) throw Error('Missing output');
  appendFileSync(process.env.GITHUB_OUTPUT,'sha='+sha+'\ncode='+code
    +'\nvariant='+(variant || 'legacy')+'\n');
  console.log('FahrCockpit source approved '+sha.slice(0,12));
}
if (process.argv[1] && path.resolve(process.argv[1])===fileURLToPath(import.meta.url))
  try { run(); } catch(e) {
    console.error('FahrCockpit release blocked: '+e.message);
    process.exitCode=1;
  }
