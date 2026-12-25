// Tasks done and new, today and the 6 days before. An Apps Script counts them in Google Tasks at each request.
const EVERY = 30;
const SCRIPT = "PASTE_YOUR_WEB_APP_URL_HERE";
const LINK = "https://tasks.google.com/";
const M = Modifier, P = ColorProvider, { Normal, SemiBold } = FontWeight, middle = Alignment.CenterVertically, center = Alignment.CenterHorizontally, gap = Arrangement.spacedBy;
// The ground changes with the month, January first. Yellow is "done" all year.
const MONTHS = ["#1F5F8B", "#7A2E6B", "#0F5A4E", "#5B3FA0", "#3B6610", "#0A4FA3", "#A8322D", "#00646F", "#34348C", "#94400A", "#7A1F35", "#03642B"];
const mix = (hex, to, share) => "#" + [1, 3, 5].map(i => Math.round(parseInt(hex.slice(i, i + 2), 16) * (1 - share) + to * share).toString(16).padStart(2, "0")).join("");
const colorsOf = ctx => {
  const day = MONTHS[new Date(dayOf(ctx.now, ctx.timeZone) * DAY).getUTCMonth()], night = mix(day, 0, 0.36);
  return { ground: P(day, night), ink: P("#FFFFFF", "#FFFFFF"), soft: P(mix(day, 255, 0.78), mix(night, 255, 0.72)), box: P(mix(day, 0, 0.2), mix(night, 0, 0.28)), track: P(mix(day, 255, 0.38), mix(night, 255, 0.38)), accent: P("#EFDD71", "#EFDD71"), onAccent: P(night, night) };
};

const DAY = 86400000;
const dayAt = (year, month, day) => Date.UTC(year, month - 1, day) / DAY;
const FORMATS = new Map(), formatOf = (locale, options) => { const key = locale + JSON.stringify(options); if (!FORMATS.has(key)) FORMATS.set(key, new Intl.DateTimeFormat(locale, options)); return FORMATS.get(key); };
const dayOf = (when, zone) => { const p = {}; for (const { type, value } of formatOf("en-US", { timeZone: zone, year: "numeric", month: "numeric", day: "numeric" }).formatToParts(new Date(when))) p[type] = +value; return dayAt(p.year, p.month, p.day); };
const sayDay = (day, locale, options) => formatOf(locale, { ...options, timeZone: "UTC" }).format(new Date(day * DAY));
const midnights = (now, n = 3) => Array.from({ length: n }, (_, i) => { const d = new Date(now); return { at: new Date(d.getFullYear(), d.getMonth(), d.getDate() + i + 1).getTime() + 1000, state: {} }; });

const edge = ctx => (ctx.width < 150 || ctx.height < 130 ? 16 : 20);
const say = (text, size, weight, color, m = M, more) => Text(String(text), m, { fontSize: size, fontWeight: weight, color, letterSpacing: 0, maxLines: 1, overflow: TextOverflow.Ellipsis, ...more });
const heroSize = (value, room, most = 34) => [48, 34, 28].find(s => s <= most && [...String(value)].reduce((w, c) => w + (/[a-z .,:]/.test(c) ? 0.52 : 0.6), 0) * s <= room * 0.92) ?? 20;
const keep = (ctx, values) => {
  if (!Array.isArray(values)) throw new Error("The script sent another form");
  const rows = values.filter(r => Array.isArray(r) && /^\d{1,2}-\d{1,2}$/.test(String(r[0]))).map(r => ({ d: String(r[0]), n: Number(r[1]) || 0, k: Number(r[2]) || 0 })).slice(-7);
  if (values.length > 1 && !rows.length) throw new Error("The script sent other columns");
  ctx.state.rows = rows;
  ctx.state.at = ctx.now;
};

// The numbers that every size shows.
const read = ctx => {
  const rows = ctx.state.rows;
  if (!rows?.length) return null;
  const now = dayOf(ctx.now, ctx.timeZone), year = new Date(now * DAY).getUTCFullYear();
  const days = rows.map(r => { const [m, d] = r.d.split("-").map(Number), day = dayAt(year, m, d); return { day: day > now + 7 ? dayAt(year - 1, m, d) : day, fresh: r.n, done: r.k }; });
  const last = days[days.length - 1], sum = k => days.reduce((n, d) => n + d[k], 0), before = days.slice(0, -1);
  const done = sum("done"), fresh = sum("fresh"), late = ctx.now - ctx.state.at > 2 * EVERY * 60000;
  const name = last.day === now ? "Today" : last.day === now - 1 && ctx.width >= 300 ? "Yesterday" : sayDay(last.day, ctx.locale, { weekday: "short", day: "numeric" });
  const age = Math.floor((ctx.now - ctx.state.at) / 3600000);
  return { days, last, done, fresh, best: days.reduce((a, d) => (d.done >= a.done ? d : a)), pct: fresh ? Math.round(done / fresh * 100) + "%" : "–", net: fresh - done, usual: before.length ? Math.round(before.reduce((n, d) => n + d.done, 0) / before.length) : 0,
    top: Math.max(1, ...days.map(d => Math.max(d.fresh, d.done))), name, title: late && age > 0 && last.day === now ? (ctx.width < 320 ? "" : name + " · ") + age + "h old" : name === "Today" && (ctx.width >= 300 || ctx.width >= 170 && ctx.width < 250) ? "Tasks today" : name };
};

widget = {
  initialState: { rows: null, at: 0 },
  refreshMinutes: EVERY,
  async load(ctx) {
    const r = await fetch(SCRIPT);
    if (!r.ok) throw new Error("The script answered " + r.status);
    keep(ctx, (await r.json()).values);
  },
  timeline(ctx) { return midnights(ctx.now); },
  actions: {
    async refresh(ctx) {
      const r = await fetch(SCRIPT, { method: "POST", headers: { "Content-Type": "text/plain" }, body: "refresh" });
      if (!r.ok) throw new Error("The script answered " + r.status);
      const { values } = await r.json();
      if (values) keep(ctx, values);
    },
  },
  lockScreen: {
    circular: ctx => { const s = read(ctx), n = s ? s.last.done : 0;
      return Box(M.fillMaxSize().padding(4).semantics({ contentDescription: s ? n + " tasks done, " + s.last.fresh + " new" : "Tasks, no data yet" }), { contentAlignment: Alignment.Center },
        CircularProgressIndicator(M.fillMaxSize(), { progress: s ? Math.min(1, n / Math.max(1, s.last.fresh)) : 0, color: Color.White, trackColor: Color(0x40FFFFFF) }),
        Column(M.padding(6), { horizontalAlignment: center }, Icon("check", M.size(14), { bold: true }), say(s ? n : "–", 18, FontWeight.Bold, Color.White, M, { lineHeight: 20 }))); },
    rectangular: ctx => { const s = read(ctx);
      return Column(M.fillMaxSize().padding({ horizontal: 18, vertical: 8 }), { verticalArrangement: Arrangement.Center },
        say(s ? (ctx.width < 150 ? "" : "Tasks · ") + s.name + (ctx.width < 150 ? " tasks" : "") : "Tasks", 12, Normal, Color.White), say(s ? s.last.done + " of " + s.last.fresh : "No data yet", ctx.width < 150 ? 14 : 18, FontWeight.Bold, Color.White)); },
  },
  render(ctx) {
    const K = colorsOf(ctx), W = ctx.width, H = ctx.height, E = edge(ctx), f = ctx.size, s = read(ctx), room = W - 2 * E, small = W < 320 ? 13 : 15, side = W < 340 ? 0.4 : 0.37, g = f === "large" ? 6 : 3;
    const root = child => MaterialTheme({ colorScheme: { primary: K.accent, onPrimary: K.onAccent } }, Surface({ color: K.ground, contentColor: K.ink }, child));
    const refresh = FilledIconButton(M.size(24).requiredSize(32), { onClick: action("refresh"), colors: IconButtonDefaults.filledIconButtonColors({ containerColor: K.accent, contentColor: K.onAccent }) }, Icon("arrowClockwise", M.size(20), { bold: true, contentDescription: "Refresh" }));
    const swatch = (color, word) => Row({ verticalAlignment: middle, horizontalArrangement: gap(4) }, Box(M.size(10).background(color, RoundedCornerShape(3))), say(word, 13, Normal, K.soft));
    const legend = Row({ horizontalArrangement: gap(12), verticalAlignment: middle }, swatch(K.accent, "Done"), swatch(K.track, "New"));
    const title = (text, keyed) => Row(M.fillMaxWidth(), { verticalAlignment: middle, horizontalArrangement: gap(12) }, say(text, 15, Normal, K.soft, M.weight(1)), keyed ? legend : null, refresh);

    if (!s && H < 160) return root(Row(M.fillMaxSize().padding({ horizontal: E, vertical: 12 }), { verticalAlignment: middle, horizontalArrangement: gap(12) }, Icon("chart", M.size(36), { tint: K.accent }), say(ctx.loadError ? "No tasks now" : "No data yet", 17, SemiBold, K.ink, M.weight(1)), refresh));
    if (!s) return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(12) }, title("Tasks"),
      Column(M.weight(1).fillMaxWidth().background(K.box, RoundedCornerShape(16)).padding(12), { verticalArrangement: Arrangement.Center, horizontalAlignment: center },
        H >= 190 ? Icon("chart", M.size(36), { tint: K.accent }) : null, say(ctx.loadError ? "No tasks now" : "No data yet", 15, SemiBold, K.ink, M, { maxLines: 2, textAlign: TextAlign.Center }))));

    // The graph: the wide bar is what came in, the narrow one what got done. Done can rise above new.
    const part = v => Math.max(0.05, v / s.top);
    const bars = m => Row(f === "wide" && W < 300 ? m : m.clickable(openUrl(LINK)), { horizontalArrangement: gap(g) }, s.days.map(d =>
      Box(M.weight(1).fillMaxHeight().semantics({ contentDescription: sayDay(d.day, ctx.locale, { weekday: "long" }) + ", " + d.done + " done, " + d.fresh + " new" }), { contentAlignment: Alignment.BottomCenter },
        d.fresh ? Box(M.fillMaxWidth().fillMaxHeight(part(d.fresh)).background(K.track, RoundedCornerShape(4))) : null,
        d.done ? Box(M.fillMaxWidth(0.5).fillMaxHeight(part(d.done)).background(K.accent, RoundedCornerShape(4))) : null)));
    const cells = pick => Row(M.fillMaxWidth(), { horizontalArrangement: gap(g) }, s.days.map((d, i) => { const [text, weight, color] = pick(d, i === s.days.length - 1);
      return say(text, s.top > 99 && W < 320 && f !== "large" ? 9 : 13, weight, color, M.weight(1).semantics({ contentDescription: sayDay(d.day, ctx.locale, { weekday: "long" }) + ", " + d.done + " done, " + d.fresh + " new" }), { textAlign: TextAlign.Center, overflow: TextOverflow.Clip }); }));
    const letters = cells((d, now) => [sayDay(d.day, ctx.locale, { weekday: "narrow" }), now ? SemiBold : Normal, now ? K.ink : K.soft]);
    const counts = [cells(d => [d.done, SemiBold, K.accent]), cells(d => [d.fresh, Normal, K.soft])];
    const week = m => Column(m, { verticalArrangement: gap(4) }, bars(M.weight(1).fillMaxWidth()), letters, counts);
    const compact = () => root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(8) },
      Row(M.fillMaxWidth(), { verticalAlignment: middle, horizontalArrangement: gap(12) }, say((s.name === "Today" ? s.last.done + " done" : s.name) + " · " + s.pct, 17, FontWeight.Bold, K.ink, M.weight(1)), refresh),
      H >= 190 ? legend : null, week(M.weight(1).fillMaxWidth())));
    // Where 7 columns have no room for numbers: 1 row for each day, today first, with its lane and both counts.
    const lanes = high => { const k = Math.max(1, Math.min(7, Math.floor(high / (20 * Math.min(ctx.fontScale, 1.3)))));
      return LazyColumn(M.weight(1).fillMaxWidth().padding({ top: 4 }), items([...s.days].reverse(), { key: d => d.day }, d => Row(M.fillMaxWidth().fillParentMaxHeight(1 / k), { verticalAlignment: middle, horizontalArrangement: gap(6) },
        say(sayDay(d.day, ctx.locale, { weekday: W < 170 ? "narrow" : "short" }), 13, Normal, K.soft, M.width(W < 170 ? 14 : 30)),
        Box(M.weight(1).height(12), { contentAlignment: Alignment.CenterStart }, d.fresh ? Box(M.fillMaxWidth(Math.max(0.1, d.fresh / s.top)).height(12).background(K.track, RoundedCornerShape(3))) : null, d.done ? Box(M.fillMaxWidth(Math.max(0.1, d.done / s.top)).height(6).background(K.accent, RoundedCornerShape(3))) : null),
        say(d.done, 13, SemiBold, K.accent, M.width(s.top > 99 ? 26 : 18), { textAlign: TextAlign.End }), say(d.fresh, 13, Normal, K.soft, M.width(s.top > 99 ? 26 : 18), { textAlign: TextAlign.End })))); };
    const big = (value, width, most = 34) => say(value, heroSize(value, width, most), FontWeight.Bold, K.ink);
    const done = s.last.done + " done", fresh = s.last.fresh + " new";

    if (f === "wide" && W < 300 && H >= 160) return compact();
    if (f === "small" && W >= 170) return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(4) },
      Row(M.fillMaxWidth(), { verticalAlignment: middle, horizontalArrangement: gap(8) }, Box(M.weight(1), s.name === "Today" ? big(done, room - 32, 28) : say(s.name + ": " + s.last.done, 20, FontWeight.Bold, K.ink)), refresh),
      say(fresh + " · " + s.pct, 13, Normal, K.soft), lanes(H - 2 * E - 62)));
    if (f === "small") return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(4) },
      title(s.title), big(done, room, H < 190 ? 28 : 34), W < 170 || H < 190 ? say(fresh + " · " + s.pct, 13, Normal, K.soft) : [say(fresh, 13, Normal, K.soft), say(s.pct + " productive", 13, SemiBold, K.ink)], bars(M.weight(1).fillMaxWidth().padding({ top: 4 }))));

    if (f === "wide" && H < 160) return root(Row(M.fillMaxSize().padding({ horizontal: E, vertical: 16 }), { verticalAlignment: middle, horizontalArrangement: gap(16) },
      Column(M.width(room * 0.45), { verticalArrangement: gap(4) }, big(done, room * 0.45, 28), say(fresh + " · " + s.pct, 13, Normal, K.soft)), bars(M.weight(1).fillMaxHeight()), refresh));

    if (f === "wide") return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(8) }, title(s.title, true),
      Row(M.weight(1).fillMaxWidth(), { horizontalArrangement: gap(W < 340 ? 12 : 16) },
        Column(M.width(room * side).fillMaxHeight(), { verticalArrangement: gap(4) }, big(done, room * side), say(fresh, small, Normal, K.soft), Spacer(M.weight(1)), say(s.pct + " productive", small, SemiBold, K.ink)),
        Column(M.weight(1).fillMaxHeight(), { verticalArrangement: gap(4) }, bars(M.weight(1).fillMaxWidth()), letters, counts))));

    const fact = (value, name, m = M) => Column(m, { verticalArrangement: gap(4) }, say(value, 15, SemiBold, K.ink), say(name, 13, Normal, K.soft));
    const pile = s.net > 0 ? "+" + s.net : String(s.net);
    if (f === "tall") return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(4) }, title(s.title), big(done, room), say(fresh, 15, Normal, K.soft), say(W < 150 ? s.pct + " in 7 days" : s.pct + " productive", 13, SemiBold, K.ink),
      W < 170 ? lanes(140) : [bars(M.weight(1).fillMaxWidth().padding({ top: 12 })), letters, counts], H >= 340 ? Box(M.padding({ top: 8 }), legend) : null,
      H >= 400 ? Column(M.fillMaxWidth().padding({ top: 12 }), { verticalArrangement: gap(12) }, fact(s.usual + " a day", "Usual done"), fact(pile, "New vs done")) : null));

    const facts = (...two) => Box(M.padding({ top: 8 }), Row(M.fillMaxWidth().background(K.box, RoundedCornerShape(16)).padding({ horizontal: 14, vertical: 12 }), { horizontalArrangement: gap(12) }, two.map(([v, n]) => fact(v, n, M.weight(1)))));
    const half = (room - 12) / 2;
    return root(Column(M.fillMaxSize().padding(E), { verticalArrangement: gap(4) }, title(s.title, true),
      Row(M.fillMaxWidth().padding({ top: 4 }), { horizontalArrangement: gap(12), verticalAlignment: Alignment.Bottom },
        Column(M.weight(1), { verticalArrangement: gap(4) }, big(done, half, H >= 480 ? 48 : 34), say(fresh, 15, Normal, K.soft)),
        Column(M.weight(1), { verticalArrangement: gap(4) }, say(s.pct, heroSize(done, half, 28), FontWeight.Bold, K.accent), say("productive", 15, Normal, K.soft))),
      bars(M.weight(1).fillMaxWidth().padding({ top: 12 })), letters,
      counts,
      H >= 380 ? facts([s.usual + " a day", "Usual done"], [pile, "New vs done"]) : null,
      H >= 480 ? facts([s.best.done + " done", "Best: " + sayDay(s.best.day, ctx.locale, { weekday: "short" })], [s.done + " of " + s.fresh, "Done, 7 days"]) : null));
  },
};
