(function () {
  "use strict";

  /* ---------- Pictures: simple line drawings, drawn in the page's picture colour ---------- */
  var PIC = {
    flow:
      '<svg viewBox="0 0 300 150" fill="none" stroke="currentColor" stroke-width="2">' +
      '<rect x="10" y="20" width="72" height="40"/><rect x="114" y="20" width="72" height="40"/><rect x="218" y="20" width="72" height="40"/>' +
      '<rect x="114" y="94" width="72" height="40"/><path d="M82 40h32M186 40h32M150 60v34"/>' +
      '<path d="M108 36l6 4-6 4M212 36l6 4-6 4M146 88l4 6 4-6"/>' +
      '<path d="M22 34h48M22 44h34M126 34h48M126 44h30M230 34h48M230 44h40M126 108h48M126 118h28" stroke-width="3" opacity=".55"/></svg>',
    phone:
      '<svg viewBox="0 0 120 230" fill="none" stroke="currentColor" stroke-width="2">' +
      '<rect x="4" y="4" width="112" height="222" rx="14"/><rect x="16" y="22" width="60" height="7" fill="currentColor" stroke="none" opacity=".5"/>' +
      '<rect x="16" y="44" width="88" height="56" rx="6" opacity=".7"/><path d="M26 86l18-20 14 14 10-8 18 14" opacity=".7"/>' +
      '<path d="M16 116h88M16 128h72M16 140h80M16 152h56" stroke-width="4" opacity=".4"/>' +
      '<rect x="16" y="176" width="88" height="22" rx="11" opacity=".7"/><circle cx="60" cy="214" r="3" fill="currentColor" stroke="none"/></svg>',
    press:
      '<svg viewBox="0 0 300 140" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">' +
      '<path d="M60 40V22h180v18M80 22V8h140v14M40 40h220M40 82h220M60 40v42M240 40v42"/>' +
      '<circle cx="150" cy="61" r="15"/><path d="M150 46v30M135 61h30"/>' +
      '<rect x="105" y="84" width="90" height="48" fill="none"/><path d="M118 96h64M118 104h28M154 104h28M118 112h28M154 112h28M118 120h64" opacity=".6"/></svg>',
    hills:
      '<svg viewBox="0 0 300 120" fill="none" stroke="currentColor" stroke-width="2">' +
      '<circle cx="232" cy="32" r="14"/><path d="M0 98c40-30 70-34 110-14s70 18 110-6 60-20 80-10"/>' +
      '<path d="M0 112c50-14 90-16 140-4s90 8 160-6" opacity=".6"/><path d="M60 70l16-20 16 20M70 62h12" opacity=".7"/></svg>'
  };

  function strip(src, date) {
    return '<div class="strip"><b>' + src + '</b><span>' + date + '</span><span class="st" role="button" aria-label="Star this story">☆</span></div>';
  }

  /* ---------- The demo edition: eight pages of sample stories ---------- */
  var PAGES = [
    { story: 0, html: strip("Field Notes", "22 Dec 2026") +
      '<h4>Workflows that write their own documentation</h4>' +
      '<p class="lead">Every automation team has the same quiet problem: the workflow changes on Tuesday and the diagram in the wiki is still from March. The fix is not more discipline. It is to stop drawing the diagram by hand.</p>' +
      '<figure>' + PIC.flow + '</figure><p class="cap">From schema to page: the drawing is generated, never edited.</p>' +
      '<p>Read the workflow\'s own definition, lay its steps out on a grid, and print the result next to the code.</p>' },
    { story: 0, html: strip("Field Notes", "22 Dec 2026") +
      '<h5>Start from the schema</h5>' +
      '<p>The definition already knows every step, every branch and every input. A small script can walk it in order:</p>' +
      '<pre>var steps = schema.getSteps();\nfor (var i = 0; i &lt; steps.length; i++) {\n  draw(steps[i], i);\n}</pre>' +
      '<p>Once the drawing comes from the definition, it can never be out of date. Review it the way you review code: side by side with the change that caused it.</p>' +
      '<p>Teams that try this tend to notice the same thing within a week. People start reading the diagrams again, because they finally trust them.</p>' },
    { story: 1, html: strip("The Margin", "21 Dec 2026") +
      '<h4>A quieter way to read the web</h4>' +
      '<p class="lead">Most of what we read now arrives in a stream that never ends. A paper is different: it is finished. There is a last page, and when you reach it you are done.</p>' +
      '<p>That small promise changes how reading feels. You stop skimming to keep up and start reading to understand.</p>' +
      '<blockquote>The best feature of a newspaper is that it runs out.</blockquote>' +
      '<p>Feeds were always meant to work this way: the sites you chose, in the order they were written, with nothing in between.</p>' },
    { story: 1, html: strip("The Margin", "21 Dec 2026") +
      '<p>Pictures deserve the same respect. A phone screenshot is tall; squeezing it into a wide box cuts off exactly the part the writer wanted you to see.</p>' +
      '<figure style="width:46%;margin:6px auto 0">' + PIC.phone + '</figure><p class="cap" style="text-align:center">A tall screenshot keeps its shape on the page.</p>' +
      '<p>Tap any picture to see it full screen, in its own colours.</p>' },
    { story: 2, html: strip("Pocket Press", "20 Dec 2026") +
      '<h4>Why the hinge makes a good spine</h4>' +
      '<figure>' + PIC.press + '</figure><p class="cap">Two pages, one fold: the oldest reading layout there is.</p>' +
      '<p class="lead">Open a foldable and you are holding something the shape of a small book. Most apps stretch a phone layout across it. A paper uses it as it is: a left page, a right page, and a fold between them.</p>' },
    { story: 2, html: strip("Pocket Press", "20 Dec 2026") +
      '<p>Close the phone and the same edition carries on, one page at a time, on the cover screen, at the same place.</p>' +
      '<h5>Turning, not scrolling</h5>' +
      '<p>A page that turns has an edge. You know where you are, how much is left, and where you were yesterday.</p>' +
      '<p>Everyday reading stays a plain tap. To go further, long-press a page and the story opens on its <span class="lk">own website</span>.</p>' +
      '<p>Nothing else asks for your attention.</p>' },
    { story: 3, html: strip("Slow Code", "19 Dec 2026") +
      '<h4>Eleven small habits of calm software</h4>' +
      '<p class="lead">Calm software does what you asked, then gets out of the way. A few of the habits we keep coming back to:</p>' +
      '<ul><li>It finishes. Lists have an end.</li><li>It keeps your place without being asked.</li><li>It moves only when you move it.</li><li>It works the same tomorrow.</li><li>It sends nothing about you anywhere.</li></ul>' +
      '<p>The rest are in the full story.</p>' },
    { end: true, html: '<div class="bl">The Hinge Times</div><p>That\'s the end of today\'s edition.</p><p>8 pages · tap Update for new stories</p>' }
  ];
  var N = PAGES.length;
  var STORY_START = [0, 2, 4, 6];
  var starred = {};

  var device = document.getElementById("device");
  var screen = document.getElementById("screen");
  var book = document.getElementById("book");
  var front = document.getElementById("front");
  var stage = document.getElementById("stage");
  var hint = document.getElementById("hint");
  var reduce = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  var i = 0;          // left page when open; the page shown when folded
  var busy = false;
  function folded() { return device.classList.contains("folded"); }

  function pageEl(idx, cls) {
    var el = document.createElement("div");
    el.className = "page " + (cls || "");
    if (idx < 0 || idx >= N) return el;      // blank paper beyond the edition
    var p = PAGES[idx];
    if (p.end) { el.className += " endpage"; el.innerHTML = p.html; return el; }
    el.innerHTML = '<div class="fill">' + p.html + '</div>' +
      '<div class="folio"><span>' + (idx + 1 < N - 1 && PAGES[idx + 1].story === p.story ? "Continued overleaf ›" : "") + '</span><span>— ' + (idx + 1) + ' —</span></div>';
    var st = el.querySelector(".st");
    if (st && starred[p.story]) st.textContent = "★";
    el.setAttribute("data-idx", idx);
    return el;
  }

  function render() {
    book.innerHTML = "";
    if (folded()) book.appendChild(pageEl(i, "single"));
    else { book.appendChild(pageEl(i, "left")); book.appendChild(pageEl(i + 1, "right")); }
    var last = folded() ? i + 1 : i + 2;
    book.setAttribute("aria-label", "Page " + (i + 1) + (folded() ? "" : " and " + Math.min(i + 2, N)) + " of " + N);
    hint.textContent = last >= N ? "That's the end of the edition. Tap the left side to go back." :
      (folded() ? "Tap the right side of the page to turn it, or flick it. Tap the left side to go back." :
        "Tap the right page to turn it, or flick it with a finger. Tap the left page to go back.");
  }

  function turn(leaf, from, to, done) {
    if (reduce) { done(); return; }
    leaf.style.transition = "none";
    leaf.style.transform = "rotateY(" + from + "deg)";
    var shade = leaf.querySelector(".shade");
    void leaf.offsetWidth;
    leaf.style.transition = "";
    requestAnimationFrame(function () {
      leaf.style.transform = "rotateY(" + to + "deg)";
      if (shade) shade.style.background = "rgba(0,0,0,.10)";
    });
    var finished = false;
    function end() { if (finished) return; finished = true; done(); }
    leaf.addEventListener("transitionend", end);
    setTimeout(end, 900);
  }

  function makeLeaf(frontIdx, backIdx, left, origin) {
    var leaf = document.createElement("div");
    leaf.className = "leaf";
    leaf.style.left = left;
    leaf.style.transformOrigin = origin;
    var f = pageEl(frontIdx, "front-face"); var b = pageEl(backIdx, "back");
    var sh = document.createElement("div"); sh.className = "shade";
    leaf.appendChild(f); leaf.appendChild(b); f.appendChild(sh);
    return leaf;
  }

  function next() {
    if (busy) return;
    if (folded()) {
      if (i + 1 >= N) return;
      busy = true;
      book.innerHTML = ""; book.appendChild(pageEl(i + 1, "single"));
      var leaf = makeLeaf(i, -1, "0", "left center"); book.appendChild(leaf);
      turn(leaf, 0, -180, function () { i += 1; busy = false; render(); });
    } else {
      if (i + 2 >= N) return;
      busy = true;
      book.innerHTML = ""; book.appendChild(pageEl(i, "left")); book.appendChild(pageEl(i + 3, "right"));
      var lf = makeLeaf(i + 1, i + 2, "50%", "left center"); book.appendChild(lf);
      turn(lf, 0, -180, function () { i += 2; busy = false; render(); });
    }
  }

  function prev() {
    if (busy) return;
    if (folded()) {
      if (i - 1 < 0) return;
      busy = true;
      book.innerHTML = ""; book.appendChild(pageEl(i, "single"));
      var leaf = makeLeaf(i - 1, -1, "0", "left center"); book.appendChild(leaf);
      turn(leaf, -180, 0, function () { i -= 1; busy = false; render(); });
    } else {
      if (i - 2 < 0) return;
      busy = true;
      book.innerHTML = ""; book.appendChild(pageEl(i - 2, "left")); book.appendChild(pageEl(i + 1, "right"));
      var lf = makeLeaf(i, i - 1, "0", "right center"); book.appendChild(lf);
      turn(lf, 0, 180, function () { i -= 2; busy = false; render(); });
    }
  }

  /* ---------- Taps, flicks and keys on the pages ---------- */
  var down = null;
  book.tabIndex = 0;
  book.addEventListener("pointerdown", function (e) { down = { x: e.clientX, y: e.clientY, t: e.target }; });
  book.addEventListener("pointerup", function (e) {
    if (!down) return;
    var dx = e.clientX - down.x, dy = e.clientY - down.y, target = down.t;
    down = null;
    if (Math.abs(dx) > 30 && Math.abs(dx) > Math.abs(dy)) { if (dx < 0) next(); else prev(); return; }
    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) return;
    var st = target.closest && target.closest(".st");
    if (st) {
      var pg = st.closest(".page"); var idx = +pg.getAttribute("data-idx"); var s = PAGES[idx].story;
      starred[s] = !starred[s];
      book.querySelectorAll(".page").forEach(function (p) {
        var k = p.getAttribute("data-idx"); if (k !== null && PAGES[+k].story === s) { var x = p.querySelector(".st"); if (x) x.textContent = starred[s] ? "★" : "☆"; }
      });
      return;
    }
    var r = book.getBoundingClientRect();
    var rel = (e.clientX - r.left) / r.width;
    if (folded() ? rel > 0.35 : rel > 0.5) next(); else prev();
  });
  book.addEventListener("pointercancel", function () { down = null; });
  book.addEventListener("keydown", function (e) {
    if (e.key === "ArrowRight" || e.key === "PageDown" || e.key === " ") { e.preventDefault(); next(); }
    if (e.key === "ArrowLeft" || e.key === "PageUp") { e.preventDefault(); prev(); }
  });

  /* ---------- Front page ---------- */
  function buildFront() {
    var d = new Date();
    var start = new Date(d.getFullYear(), 0, 0);
    var no = Math.floor((d - start) / 86400000);
    var date = d.toLocaleDateString("en-GB", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
    front.innerHTML =
      '<div class="fr-top"><span>Vol. I · No. ' + no + ' · ★ Starred</span><span>Update · Sources · Aa</span></div>' +
      '<div class="fr-mast">The Hinge Times</div>' +
      '<div class="fr-date"><span>' + date + '</span><span>Edition of 07:30 · 4 sources</span></div>' +
      '<div class="fr-grid">' +
        '<div class="fr-lead"><article data-story="0"><div class="fr-kick">Field Notes</div><h4>Workflows that write their own documentation</h4>' +
          '<figure>' + PIC.flow + '</figure><p>The workflow changes on Tuesday and the diagram in the wiki is still from March. The fix is to stop drawing it by hand.</p></article></div>' +
        '<div class="fr-side">' +
          '<article data-story="1"><div class="fr-kick">The Margin</div><h5>A quieter way to read the web</h5><p>A paper is finished. There is a last page, and when you reach it you are done.</p></article>' +
          '<article data-story="2"><div class="fr-kick">Pocket Press</div><h5>Why the hinge makes a good spine</h5><figure>' + PIC.press + '</figure><p>Two pages, one fold: the oldest reading layout there is.</p></article>' +
        '</div>' +
      '</div>' +
      '<div class="fr-row">' +
        '<article data-story="3"><div class="fr-kick">Slow Code</div><h5>Eleven small habits of calm software</h5><p>It finishes. It keeps your place. It moves only when you move it.</p></article>' +
        '<article data-story="1"><div class="fr-kick">The Margin</div><h5>Pictures that keep their shape</h5><figure>' + PIC.hills + '</figure><p>Tall screenshots stay tall; wide diagrams stay wide.</p></article>' +
        '<article data-story="2"><div class="fr-kick">Pocket Press</div><h5>Turning, not scrolling</h5><p>A page that turns has an edge: you always know where you are.</p></article>' +
      '</div>' +
      '<div class="fr-brief"><b>In brief</b><ul><li>Share a site from Chrome to add it as a source.</li><li>Star a story to keep it after it leaves the feed.</li><li>Night paper for late reading.</li></ul></div>';
    front.querySelectorAll("article").forEach(function (a) {
      a.addEventListener("click", function () {
        var s = +a.getAttribute("data-story");
        i = STORY_START[s];
        if (!folded() && i % 2) i -= 1;
        setMode("pages");
      });
    });
  }

  /* ---------- Controls ---------- */
  var mode = "pages";
  function setMode(m) {
    mode = m;
    document.querySelectorAll("[data-mode]").forEach(function (b) { b.setAttribute("aria-pressed", b.getAttribute("data-mode") === m ? "true" : "false"); });
    if (m === "front") { buildFront(); front.hidden = false; book.style.display = "none"; front.scrollTop = 0; hint.textContent = "Scroll the front page, and tap a story to open the paper at it."; }
    else { front.hidden = true; book.style.display = ""; render(); }
  }
  document.querySelectorAll("[data-mode]").forEach(function (b) { b.addEventListener("click", function () { setMode(b.getAttribute("data-mode")); }); });

  var META = { paper: "#FFFFFF", sepia: "#F4ECD8", night: "#151412" };
  function setTheme(t, save) {
    document.documentElement.setAttribute("data-theme", t);
    screen.className = "screen theme-" + t;
    document.querySelectorAll("[data-theme]").forEach(function (o) {
      if (o === document.documentElement) return;
      o.setAttribute("aria-pressed", o.getAttribute("data-theme") === t ? "true" : "false");
    });
    var m = document.querySelector('meta[name="theme-color"]'); if (m) m.setAttribute("content", META[t]);
    if (save) { try { localStorage.setItem("htTheme", t); } catch (e) {} }
  }
  document.querySelectorAll("button[data-theme]").forEach(function (b) {
    b.addEventListener("click", function () { setTheme(b.getAttribute("data-theme"), true); });
  });
  setTheme(document.documentElement.getAttribute("data-theme") || "paper", false);

  var SIZE = { unfolded: [628, 600], folded: [300, 640] };
  function fit() {
    var k = folded() ? "folded" : "unfolded";
    var w = SIZE[k][0], h = SIZE[k][1];
    var avail = stage.clientWidth;
    var s = Math.min(1, avail / w);
    device.style.transform = "translateX(-50%) scale(" + s + ")";
    stage.style.height = Math.round(h * s) + "px";
  }
  var foldBtn = document.getElementById("foldBtn");
  foldBtn.addEventListener("click", function () {
    var nowFolded = !folded();
    device.classList.toggle("folded", nowFolded);
    device.classList.toggle("unfolded", !nowFolded);
    foldBtn.textContent = nowFolded ? "Unfold the phone" : "Fold the phone";
    foldBtn.setAttribute("aria-pressed", nowFolded ? "true" : "false");
    if (!nowFolded && i % 2) i -= 1;     // a spread always starts on an even page
    fit();
    if (mode === "front") buildFront(); else render();
  });
  window.addEventListener("resize", fit);

  render();
  fit();

  /* ---------- Feature animations run only while their card is on screen ---------- */
  if ("IntersectionObserver" in window) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) { en.target.classList.toggle("inview", en.isIntersecting); });
    }, { threshold: 0.35 });
    document.querySelectorAll(".card").forEach(function (c) { io.observe(c); });
  } else {
    document.querySelectorAll(".card").forEach(function (c) { c.classList.add("inview"); });
  }

  /* ---------- Latest version from GitHub ---------- */
  fetch("https://api.github.com/repos/imtrinity94/The-Hinge-Times/releases/latest")
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (d) {
      if (!d || !d.tag_name) return;
      var when = d.published_at ? new Date(d.published_at).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" }) : "";
      document.querySelectorAll("[data-version]").forEach(function (el) { el.textContent = "Version " + d.tag_name.replace(/^v/, "") + (when ? ", " + when : ""); });
    })
    .catch(function () {});
})();
