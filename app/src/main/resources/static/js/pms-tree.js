// Collapsible WBS + trace tree. Open nodes are remembered, so a button press (full page reload) keeps the view.
(function () {
  var table = document.getElementById('pm-tree');
  if (!table) return;
  var KEY = 'pms-open';
  var rows = Array.prototype.slice.call(table.querySelectorAll('tbody tr[data-node]'));
  var parentOf = {}, byNode = {};
  rows.forEach(function (r) { parentOf[r.dataset.node] = r.dataset.parent || null; byNode[r.dataset.node] = r; });

  function wbsOnly() {
    return rows.filter(function (r) { return r.dataset.node[0] === 't' && r.dataset.leaf === 'false'; })
               .map(function (r) { return r.dataset.node; });
  }
  var open;
  try { open = JSON.parse(localStorage.getItem(KEY)); } catch (e) { open = null; }
  open = new Set(Array.isArray(open) ? open : wbsOnly());

  var focus = table.querySelector('tr.focus');
  if (focus) for (var n = parentOf[focus.dataset.node]; n; n = parentOf[n]) open.add(n);

  function visible(node) {
    for (var p = parentOf[node]; p; p = parentOf[p]) if (!open.has(p)) return false;
    return true;
  }
  function render() {
    rows.forEach(function (r) {
      r.hidden = !visible(r.dataset.node);
      var b = r.querySelector('.pm-tg');
      if (b) { var on = open.has(r.dataset.node); b.textContent = on ? '▾' : '▸'; b.setAttribute('aria-expanded', on); }
    });
    try { localStorage.setItem(KEY, JSON.stringify(Array.from(open))); } catch (e) { }
  }
  table.addEventListener('click', function (e) {
    var b = e.target.closest('.pm-tg');
    if (!b) return;
    var node = b.closest('tr').dataset.node;
    open.has(node) ? open.delete(node) : open.add(node);
    render();
  });
  document.querySelectorAll('[data-tree]').forEach(function (b) {
    b.addEventListener('click', function () {
      var m = b.dataset.tree;
      open = new Set(m === 'all' ? rows.map(function (r) { return r.dataset.node; }) : m === 'wbs' ? wbsOnly() : []);
      render();
    });
  });
  render();
  if (focus) focus.scrollIntoView({ block: 'center' });
})();
