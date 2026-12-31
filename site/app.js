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


  /* Photo-like scenes for the front page, in soft grey like the app's default picture tone */
  var SCENE = {
    city:
      '<svg viewBox="0 0 300 170" preserveAspectRatio="xMidYMid slice"><defs><linearGradient id="sc1" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F6C9A0"/><stop offset=".7" stop-color="#F3A97F"/><stop offset="1" stop-color="#E98F6B"/></linearGradient></defs>' +
      '<rect width="300" height="170" fill="url(#sc1)"/><circle cx="228" cy="62" r="20" fill="#FFE7B8"/>' +
      '<path d="M0 120V78h18v-14h16v22h14V58h22v30h12V70h20v40h10V52h18v60h14V82h16v22h12V66h20v54h14V90h16v14h18V74h20v46z" fill="#B27A7E" opacity=".75"/>' +
      '<path d="M0 132V96h26v-8h20v20h18V84h24v26h14V92h22v28h12V76h26v44h12V100h20v16h16V88h22v28h16v-8h22v24z" fill="#5B4A63"/>' +
      '<g fill="#FFD98A"><rect x="150" y="84" width="4" height="5"/><rect x="158" y="84" width="4" height="5"/><rect x="150" y="94" width="4" height="5"/><rect x="66" y="92" width="4" height="5"/><rect x="74" y="100" width="4" height="5"/><rect x="236" y="96" width="4" height="5"/><rect x="244" y="104" width="4" height="5"/></g>' +
      '<rect y="132" width="300" height="38" fill="#7C6C86"/><path d="M20 142h40M90 150h60M180 144h50M240 156h40" stroke="#F3B88E" stroke-width="2" opacity=".7"/></svg>',
    hills:
      '<svg viewBox="0 0 300 170" preserveAspectRatio="xMidYMid slice"><rect width="300" height="170" fill="#BFE0F2"/>' +
      '<circle cx="64" cy="38" r="14" fill="#FFF3C4"/>' +
      '<path d="M0 104L52 54l34 30 46-52 58 62 34-26 76 50v52H0z" fill="#8FA8BE"/>' +
      '<path d="M132 32l14 16-8-3-6 6-6-6-8 3z" fill="#F4F7FA"/>' +
      '<path d="M0 120l70-36 50 24 60-30 66 34 54-14v72H0z" fill="#5E9E6A"/>' +
      '<rect y="132" width="300" height="38" fill="#4E8FB8"/><path d="M30 144h50M120 152h80M230 146h40" stroke="#CFE7F4" stroke-width="1.5" opacity=".8"/>' +
      '<g fill="#2F5E3A"><path d="M24 132l9-26 9 26z"/><path d="M40 132l7-20 7 20z"/><path d="M252 132l10-30 10 30z"/><path d="M270 132l7-18 7 18z"/></g></svg>',
    desk:
      '<svg viewBox="0 0 300 170" preserveAspectRatio="xMidYMid slice"><rect width="300" height="170" fill="#E9E1D3"/>' +
      '<rect x="210" y="16" width="64" height="44" fill="#CDE4D6"/><path d="M216 52l14-16 10 10 8-6 20 12z" fill="#7FB08E"/>' +
      '<rect y="118" width="300" height="52" fill="#B9895E"/>' +
      '<rect x="82" y="40" width="120" height="76" rx="4" fill="#3A3F46"/><rect x="88" y="46" width="108" height="62" fill="#F7F4EC"/>' +
      '<path d="M96 58h60M96 68h84M96 78h46M96 88h70M96 98h52" stroke="#8A8F98" stroke-width="3"/>' +
      '<path d="M66 116h152l10 10H56z" fill="#5A6069"/>' +
      '<rect x="232" y="92" width="22" height="26" rx="3" fill="#D9573F"/><path d="M254 98c8 0 8 12 0 12" fill="none" stroke="#D9573F" stroke-width="3"/>' +
      '<path d="M238 86c-3-6 3-8 0-14M246 86c-3-6 3-8 0-14" fill="none" stroke="#9A8F80" stroke-width="1.5"/>' +
      '<rect x="24" y="100" width="34" height="18" fill="#3E7C8C"/><rect x="28" y="92" width="26" height="8" fill="#E2B13C"/></svg>',
    racks:
      '<svg viewBox="0 0 300 170" preserveAspectRatio="xMidYMid slice"><rect width="300" height="170" fill="#DCE4EA"/>' +
      '<path d="M0 150h300v20H0z" fill="#9AA7B2"/>' +
      '<g fill="#2C3440"><rect x="34" y="22" width="66" height="128"/><rect x="117" y="14" width="66" height="136"/><rect x="200" y="22" width="66" height="128"/></g>' +
      '<g fill="#4A5566"><rect x="40" y="30" width="54" height="10"/><rect x="40" y="44" width="54" height="10"/><rect x="40" y="58" width="54" height="10"/><rect x="40" y="72" width="54" height="16"/><rect x="40" y="94" width="54" height="10"/><rect x="123" y="22" width="54" height="10"/><rect x="123" y="36" width="54" height="10"/><rect x="123" y="50" width="54" height="16"/><rect x="123" y="72" width="54" height="10"/><rect x="123" y="86" width="54" height="10"/><rect x="123" y="100" width="54" height="10"/><rect x="206" y="30" width="54" height="10"/><rect x="206" y="44" width="54" height="16"/><rect x="206" y="66" width="54" height="10"/><rect x="206" y="80" width="54" height="10"/></g>' +
      '<g><circle cx="88" cy="35" r="1.8" fill="#4ADE80"/><circle cx="88" cy="49" r="1.8" fill="#4ADE80"/><circle cx="171" cy="27" r="1.8" fill="#60A5FA"/><circle cx="171" cy="41" r="1.8" fill="#4ADE80"/><circle cx="171" cy="77" r="1.8" fill="#FBBF24"/><circle cx="254" cy="35" r="1.8" fill="#4ADE80"/><circle cx="254" cy="71" r="1.8" fill="#60A5FA"/></g>' +
      '<path d="M100 60c6 0 10 6 17 6M183 70c6 0 10-8 17-8" fill="none" stroke="#3B82F6" stroke-width="2"/></svg>',
    fold:
      '<svg viewBox="0 0 300 170" preserveAspectRatio="xMidYMid slice"><rect width="300" height="170" fill="#F1E6D2"/>' +
      '<path d="M0 128h300v42H0z" fill="#A9774E"/>' +
      '<path d="M78 30l70 8v98l-70-6z" fill="#23262B"/><path d="M152 38l70-8v100l-70 6z" fill="#23262B"/>' +
      '<path d="M84 37l60 7v86l-60-5z" fill="#FBF8F1"/><path d="M156 44l60-7v88l-60 5z" fill="#F4EEDF"/>' +
      '<path d="M92 52l44 5M92 62l44 5M92 72l30 3M164 57l44-5M164 67l44-5M164 77l30-3" stroke="#3A3A3A" stroke-width="2.5" opacity=".7"/>' +
      '<rect x="92" y="84" width="44" height="26" fill="#7DA7C9"/><rect x="164" y="84" width="44" height="26" fill="#E2A05B"/></svg>'
  };


  function strip(src, date) {
    return '<div class="strip"><b>' + src + '</b><span>' + date + '</span><span class="st" role="button" aria-label="Star this story">☆</span></div>';
  }

  /* ---------- The back page: the grids are printed here, and played in the app ---------- */
  function own() { return '<div class="strip"><b>The Hinge Times</b><span>22 Dec 2026</span></div>'; }
  var SUDOKU = '<div class="bp-sud">' + ("4.6573.18" + "1.8....2." + ".7.2.8..4" + ".53.4...2" + "...8....6" + "6.1.9...." + "..5.27.43" + "..2.....1" + "...65...9")
    .split("").map(function (c) { return "<i>" + (c === "." ? "" : c) + "</i>"; }).join("") + '</div>';
  var MINI = '<div class="bp-mini">' + ["1", "", "2", "", "3", "", "#", "", "#", "", "4", "", "", "", "", "", "#", "", "#", "", "5", "", "", "", ""]
    .map(function (c) { return c === "#" ? '<i class="k"></i>' : "<i>" + c + "</i>"; }).join("") + '</div>';

  /* ---------- The demo edition: sample stories and a back page ---------- */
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
      '<p>Long-press any picture to see it full screen, in its own colours.</p>' },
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
    { story: 4, html: own() +
      '<div class="bp-title">The Back Page</div>' +
      '<div class="bp-h">Your stars</div><h5 class="bp-sign">Capricorn</h5>' +
      '<p>The day begins in the middle, so do not worry about the beginning. Take the longer way home if the light is good.</p>' +
      '<div class="bp-h">On this day, 22 December</div>' +
      '<p class="bp-ev"><b>1808</b> Beethoven\'s Fifth Symphony is heard for the first time, in a cold theatre in Vienna.</p>' +
      '<p class="bp-ev"><b>1937</b> The Lincoln Tunnel opens to traffic between New York and New Jersey.</p>' },
    { story: 5, html: own() +
      '<div class="bp-h">Sudoku</div>' + SUDOKU +
      '<div class="bp-h">The Mini Crossword</div><div class="bp-cw">' + MINI +
      '<div><b>Across</b><br>1 It comes from cane<br>4 The Pacific is one<br>5 After eighth<br><b>Down</b><br>1 It stirs the tea<br>2 Colour of grass<br>3 Big cattle farm</div></div>' },
    { end: true, html: '<div class="bl">The Hinge Times</div><p>That\'s the end of today\'s edition.</p><p>9 pages · tap Update for new stories</p>' }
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
    function fig(k) { return '<figure class="ph">' + SCENE[k] + '</figure>'; }
    front.innerHTML =
      '<div class="fr-top"><span>Vol. I · No. ' + no + ' · ★ Starred</span><span>Update · Sources · Aa</span></div>' +
      '<div class="fr-mast">The Hinge Times</div>' +
      '<div class="fr-date"><span>' + date + '</span><span>Edition of 07:30 · 14 stories</span></div>' +
      '<div class="fr-back"><b>Back page</b>' + [["Sudoku", 8], ["Crossword", 8], ["Your stars", 7], ["On this day", 7]]
        .map(function (x) { return '<button type="button" data-page="' + x[1] + '">' + x[0] + '</button>'; }).join("") + '</div>' +
      '<div class="fr-grid">' +
        '<div class="fr-lead"><article data-story="2"><div class="fr-kick">Pocket Press</div><h4>Why the hinge makes a good spine</h4>' +
          fig("fold") + '<p>Open a foldable and you are holding something the shape of a small book. A paper uses it as it is: a left page, a right page, and a fold between them.</p></article></div>' +
        '<div class="fr-side">' +
          '<article data-story="0"><div class="fr-kick">Field Notes</div><h5>The rack that runs the lab</h5>' + fig("racks") + '<p>Three hosts, one cluster, and a weekend of patient cabling.</p></article>' +
          '<article data-story="1"><div class="fr-kick">The Margin</div><h5>A quieter way to read the web</h5><p>A paper is finished. There is a last page, and when you reach it you are done.</p></article>' +
        '</div>' +
      '</div>' +
      '<div class="fr-row">' +
        '<article data-story="3"><div class="fr-kick">Slow Code</div><h5>Eleven habits of calm software</h5>' + fig("desk") + '<p>It finishes. It keeps your place. It moves only when you move it.</p></article>' +
        '<article data-story="1"><div class="fr-kick">The Margin</div><h5>Morning light over the old town</h5>' + fig("city") + '<p>A photo essay from the walk to work, before the shops open.</p></article>' +
        '<article data-story="2"><div class="fr-kick">Pocket Press</div><h5>Hills, a lake and no signal</h5>' + fig("hills") + '<p>Two days offline, and the paper still had every story waiting.</p></article>' +
      '</div>' +
      '<div class="fr-brief"><b>In brief</b><ul>' +
        '<li data-story="0">Workflows that write their own documentation</li>' +
        '<li data-story="3">Share a site from Chrome to add it as a source</li>' +
        '<li data-story="1">Star a story to keep it after it leaves the feed</li>' +
      '</ul></div>';
    front.querySelectorAll("[data-page]").forEach(function (a) {
      a.addEventListener("click", function () {
        i = +a.getAttribute("data-page");
        if (!folded() && i % 2) i -= 1;
        setMode("pages");
      });
    });
    front.querySelectorAll("[data-story]").forEach(function (a) {
      a.addEventListener("click", function () {
        var st = +a.getAttribute("data-story");
        i = STORY_START[st];
        if (!folded() && i % 2) i -= 1;
        setMode("pages");
      });
    });
  }

  /* ---------- Controls ---------- */
  function setMode(m) {
    mode = m;
    document.querySelectorAll("[data-mode]").forEach(function (b) { b.setAttribute("aria-pressed", b.getAttribute("data-mode") === m ? "true" : "false"); });
    screen.classList.toggle("on-front", m === "front");
    if (m === "front") { buildFront(); front.hidden = false; book.style.display = "none"; front.scrollTop = 0; hint.textContent = "This is the front page. Scroll it, and tap a story to open the paper at that story."; }
    else { front.hidden = true; book.style.display = ""; render(); }
  }
  document.querySelector(".app-mast").addEventListener("click", function () { setMode("front"); });
  document.querySelectorAll("[data-mode]").forEach(function (b) { b.addEventListener("click", function () { setMode(b.getAttribute("data-mode")); }); });

  var mode = "front";
  var tone = "color";
  var META = { paper: "#FFFFFF", sepia: "#F4ECD8", night: "#151412" };
  var systemDark = window.matchMedia("(prefers-color-scheme: dark)");
  var paper = "paper";     // the choice: paper, sepia, night, or auto to follow the device
  function setTheme(choice, save) {
    paper = choice;
    var t = choice === "auto" ? (systemDark.matches ? "night" : "paper") : choice;
    document.documentElement.setAttribute("data-theme", t);
    screen.className = "screen theme-" + t + (mode === "front" ? " on-front" : "") + " tone-" + tone;
    document.querySelectorAll("[data-theme]").forEach(function (o) {
      if (o === document.documentElement) return;
      o.setAttribute("aria-pressed", o.getAttribute("data-theme") === choice ? "true" : "false");
    });
    var m = document.querySelector('meta[name="theme-color"]'); if (m) m.setAttribute("content", META[t]);
    if (save) { try { localStorage.setItem("htTheme", choice); } catch (e) {} }
  }
  document.querySelectorAll("button[data-theme]").forEach(function (b) {
    b.addEventListener("click", function () { setTheme(b.getAttribute("data-theme"), true); });
  });
  var saved = null;
  try { saved = localStorage.getItem("htTheme"); } catch (e) {}
  setTheme(saved === "auto" ? "auto" : document.documentElement.getAttribute("data-theme") || "paper", false);
  systemDark.addEventListener("change", function () { if (paper === "auto") setTheme("auto", false); });

  // Both halves of the phone are the same size, so the closed phone is exactly half of the open one.
  var SIZE = { unfolded: [592, 640], folded: [296, 640] };
  function scaleFor(k) { return Math.min(1, stage.clientWidth / SIZE[k][0]); }
  function fit() {
    var k = folded() ? "folded" : "unfolded";
    var s = scaleFor(k);
    device.style.transform = "translateX(-50%) scale(" + s + ")";
    stage.style.height = Math.round(SIZE[k][1] * s) + "px";
  }

  /* ---------- Folding and unfolding ----------
     The phone is swapped for a 3D stand-in made of copies: the right half lies still, and the left
     half swings on the hinge with the cover screen on its back. The real phone returns at the end. */
  var FOLD_MS = 1200;
  var endFold = null;      // finishes a running fold at once

  function copyOfDevice() {
    var c = device.cloneNode(true);
    c.removeAttribute("id"); c.removeAttribute("aria-label");
    c.querySelectorAll("[id]").forEach(function (el) { if (!el.closest("svg")) el.removeAttribute("id"); });
    c.querySelectorAll("[tabindex]").forEach(function (el) { el.removeAttribute("tabindex"); });
    c.style.transform = "none"; c.style.left = "0";
    var shade = document.createElement("div"); shade.className = "rig-shade";
    c.querySelector(".screen").appendChild(shade);
    return c;
  }
  function rigPart(cls, copy) {
    var el = document.createElement("div");
    el.className = cls;
    el.appendChild(copy);
    return el;
  }

  // The metal edge of one half: strips standing around its outline, so the phone has real thickness.
  // Drawn for the right half; the left half is its mirror image.
  var THICK = 14, CORNER = 30;
  function addEdge(parent, mirror) {
    var w = SIZE.folded[0], h = SIZE.folded[1], pts = [[0, 0]], a;
    for (a = -90; a <= 0; a += 15) pts.push([w - CORNER + CORNER * Math.cos(a * Math.PI / 180), CORNER + CORNER * Math.sin(a * Math.PI / 180)]);
    for (a = 0; a <= 90; a += 15) pts.push([w - CORNER + CORNER * Math.cos(a * Math.PI / 180), h - CORNER + CORNER * Math.sin(a * Math.PI / 180)]);
    pts.push([0, h], [0, 0]);
    for (var n = 1; n < pts.length; n++) {
      var x1 = pts[n - 1][0], y1 = pts[n - 1][1], x2 = pts[n][0], y2 = pts[n][1];
      if (mirror) { x1 = w - x1; x2 = w - x2; }
      var el = document.createElement("div"); el.className = "rig-edge";
      el.style.width = (Math.hypot(x2 - x1, y2 - y1) + 0.5) + "px";
      el.style.transform = "translate3d(" + x1 + "px," + y1 + "px,0) rotateZ(" + Math.atan2(y2 - y1, x2 - x1) + "rad) rotateX(-90deg)";
      parent.appendChild(el);
    }
  }

  function animateFold(closing, change) {
    var closedScroll, openScroll, cover, open;
    function grab() {
      if (folded()) { cover = copyOfDevice(); closedScroll = front.scrollTop; }
      else { open = copyOfDevice(); openScroll = front.scrollTop; }
    }
    grab(); change(); grab();

    var rig = document.createElement("div"); rig.className = "rig"; rig.setAttribute("aria-hidden", "true");
    var body = document.createElement("div"); body.className = "rig-body";
    var right = rigPart("rig-half rig-right", open);
    var swing = document.createElement("div"); swing.className = "rig-swing";
    var left = rigPart("rig-half rig-left", open.cloneNode(true));
    var back = rigPart("rig-half rig-cover", cover);
    swing.appendChild(left); swing.appendChild(back);
    var side = document.createElement("div"); side.className = "rig-side";
    side.appendChild(right);
    addEdge(side, false); addEdge(swing, true);
    body.appendChild(side); body.appendChild(swing);
    var shadow = document.createElement("div"); shadow.className = "rig-shadow";
    rig.appendChild(shadow); rig.appendChild(body); stage.appendChild(rig);
    [[right, openScroll], [left, openScroll], [back, closedScroll]].forEach(function (x) { x[0].querySelector(".front").scrollTop = x[1]; });
    device.style.visibility = "hidden";

    var sOpen = scaleFor("unfolded"), sClosed = scaleFor("folded");
    var HEADER = 80, top0 = stage.getBoundingClientRect().top;
    var follow = !closing && top0 < HEADER && HEADER + SIZE.unfolded[1] * sOpen + 60 < window.innerHeight;
    function draw(c) {                     // c: 0 is fully open, 1 is fully closed
      var s = sOpen + (sClosed - sOpen) * c;
      var tilt = Math.sin(c * Math.PI);    // most shade when the moving half stands upright
      body.style.transform = "scale3d(" + s + "," + s + "," + s + ") translate3d(" + (-SIZE.folded[0] / 2 * c) + "px,0," + (-THICK * c) + "px)";
      swing.style.transform = "rotateY(" + (180 * c) + "deg)";
      left.style.setProperty("--shade", 0.38 * tilt);
      back.style.setProperty("--shade", 0.3 * tilt);
      right.style.setProperty("--shade", 0.32 * c);
      // The shadow is one piece under both halves, as wide as the phone looks at this moment
      var half = SIZE.folded[0] * s, reach = Math.max(0, Math.cos(c * Math.PI)) * half;
      shadow.style.width = (half + reach) + "px";
      shadow.style.height = SIZE.folded[1] * s + "px";
      shadow.style.transform = "translateX(" + (-half / 2 * c - reach) + "px)";
      stage.style.height = Math.round(SIZE.folded[1] * s) + "px";
      // If the top of the phone is hidden, glide up as it opens, so the unfolding stays in view
      if (follow) window.scrollBy({ top: stage.getBoundingClientRect().top - (HEADER + (top0 - HEADER) * c), behavior: "instant" });
    }

    var t0 = null, frame;
    function step(t) {
      if (t0 === null) t0 = t;
      var k = Math.min(1, (t - t0) / FOLD_MS);
      var e = k < 0.5 ? 4 * k * k * k : 1 - Math.pow(-2 * k + 2, 3) / 2;
      draw(closing ? e : 1 - e);
      if (k < 1) frame = requestAnimationFrame(step); else endFold();
    }
    endFold = function () {
      cancelAnimationFrame(frame);
      endFold = null;
      rig.remove();
      device.style.visibility = "";
      fit();
    };
    draw(closing ? 0 : 1);
    frame = requestAnimationFrame(step);
  }

  // Any click, or a resize, finishes the fold first so the copies never show an old setting.
  document.addEventListener("click", function () { if (endFold) endFold(); }, true);
  window.addEventListener("resize", function () { if (endFold) endFold(); });

  var foldBtn = document.getElementById("foldBtn");
  foldBtn.addEventListener("click", function () {
    var nowFolded = !folded();
    function change() {
      device.classList.toggle("folded", nowFolded);
      device.classList.toggle("unfolded", !nowFolded);
      if (!nowFolded && i % 2) i -= 1;     // a spread always starts on an even page
      if (mode === "front") buildFront(); else render();
    }
    foldBtn.textContent = nowFolded ? "Unfold the phone" : "Fold the phone";
    foldBtn.setAttribute("aria-pressed", nowFolded ? "true" : "false");
    // Plays even with "reduce motion" on (Windows: Animation effects off): it is short, and it
    // only ever runs because the reader pressed this button.
    animateFold(nowFolded, change);
  });
  window.addEventListener("resize", fit);

  setMode("front");
  fit();

  document.querySelectorAll("[data-tone]").forEach(function (b) {
    b.addEventListener("click", function () {
      tone = b.getAttribute("data-tone");
      screen.classList.remove("tone-color", "tone-soft", "tone-bw");
      screen.classList.add("tone-" + tone);
      document.querySelectorAll("[data-tone]").forEach(function (o) { o.setAttribute("aria-pressed", o === b ? "true" : "false"); });
    });
  });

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
