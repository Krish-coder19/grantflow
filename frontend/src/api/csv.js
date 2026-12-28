/*
 * ======================================================================
 * FILE: csv.js
 * Small helper to export report tables to a CSV file in the browser (no backend call).
 * ======================================================================
 */
/** Downloads rows (array of objects) as a CSV file - used by the reports (FR-043..046). */
export function downloadCsv(fileName, rows, columns) {
  // Columns to export: the given list, or all keys of the first row.
  const cols = columns || Object.keys(rows[0] || {});
  // Escapes one value: quotes it if it contains a comma, quote or newline.
  const esc = (v) => {
    if (v === null || v === undefined) return '';
    const s = typeof v === 'object' ? JSON.stringify(v) : String(v);
    return /[",\n]/.test(s) ? `"${s.replaceAll('"', '""')}"` : s;
  };
  const csv = [cols.join(','), ...rows.map((r) => cols.map((c) => esc(r[c])).join(','))].join('\n');
  // Creates the file in memory and clicks a temporary link to download it.
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = fileName;
  a.click();
  URL.revokeObjectURL(a.href);
}
