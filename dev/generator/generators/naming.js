'use strict';

// Root of the KMP features package, relative to the repo root (where `yo` is run).
const FEATURES = 'shared/src/commonMain/kotlin/org/plantaludum/mobileapp/features';

function words(s) {
  return s
    .replace(/([a-z0-9])([A-Z])/g, '$1 $2')
    .split(/[^a-zA-Z0-9]+/)
    .filter(Boolean);
}

function pascal(s) {
  return words(s)
    .map((w) => w[0].toUpperCase() + w.slice(1).toLowerCase())
    .join('');
}

function camel(s) {
  const p = pascal(s);
  return p ? p[0].toLowerCase() + p.slice(1) : p;
}

// Kotlin package segments must be valid identifiers; kebab-case ones get backticked
// (matches the existing `debug-profile` feature).
function pkgSeg(name) {
  return /^[a-zA-Z_][a-zA-Z0-9_]*$/.test(name) ? name : '`' + name + '`';
}

module.exports = { FEATURES, pascal, camel, pkgSeg };
