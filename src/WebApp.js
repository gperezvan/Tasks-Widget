// Web address for the Claude home screen widget. It only returns counts per day, never task names.

const DAYS = 7;

// Automatic update of the widget.
function doGet() {
  return counts();
}

// Refresh button of the widget.
function doPost() {
  return counts();
}

// Counts the tasks of the last DAYS days. A result is reused for 10 seconds, so the address can't be flooded.
function counts() {
  const cache = CacheService.getScriptCache();
  let body = cache.get('counts');
  if (!body) {
    const tz = Session.getScriptTimeZone();
    const end = Utilities.formatDate(new Date(), tz, 'yyyy-MM-dd');
    const start = new Date(end + 'T00:00:00Z');
    start.setUTCDate(start.getUTCDate() - (DAYS - 1));
    const stats = getStats(fetchTaskLists(), start.toISOString().slice(0, 10), end, tz);
    const rows = stats.days.map(d => [d.date.slice(5), String(d.new), String(d.done)]);
    body = JSON.stringify({ values: [['Day', 'New', 'Done'], ...rows] });
    cache.put('counts', body, 10);
  }
  return ContentService.createTextOutput(body).setMimeType(ContentService.MimeType.JSON);
}
