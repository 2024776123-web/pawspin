<?php
require __DIR__ . '/config.php';

// Tukar aksara HTML jadi teks biasa (lawan XSS)
function e($text) {
    return htmlspecialchars($text ?? '', ENT_QUOTES, 'UTF-8');
}

$badges = ['Needs Help' => 'help', 'Feeding Spot' => 'feed', 'Up for Adoption' => 'adopt'];

// 1. Kira jumlah laporan setiap kategori (untuk kad ringkasan)
$counts = array_fill_keys(array_keys($badges), 0);
$result = $conn->query("SELECT category, COUNT(*) AS total FROM reports GROUP BY category");
foreach ($result as $row) {
    $counts[$row['category']] = (int) $row['total'];
}

// 2. Baca pilihan filter dan carian dari URL
$category = $_GET['category'] ?? '';
if (!is_string($category) || !isset($badges[$category])) {
    $category = '';          // kategori pelik = tunjuk semua
}
$search = $_GET['q'] ?? '';
$search = is_string($search) ? trim($search) : '';

// 3. Ambil laporan yang padan guna prepared statement
$like = '%' . addcslashes($search, '%_\\') . '%';
$stmt = $conn->prepare(
    "SELECT * FROM reports
     WHERE (? = '' OR category = ?)
       AND (username LIKE ? OR description LIKE ?)
     ORDER BY created_at DESC, id DESC"
);
$stmt->bind_param('ssss', $category, $category, $like, $like);
$stmt->execute();
$reports = $stmt->get_result()->fetch_all(MYSQLI_ASSOC);
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>PawsPin Dashboard</title>
<style>
  * { box-sizing: border-box; }
  body { margin: 0; font-family: "Segoe UI", sans-serif; background: #FFFBF0; color: #3E2723; }
  header { background: #FFC107; padding: 20px 24px; }
  h1 { margin: 0; }
  header p { margin: 4px 0 0; }
  main { padding: 24px; }

  .cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 16px; }
  .card { background: #fff; border: 1px solid #F0E2B6; border-radius: 12px; padding: 16px;
          color: inherit; text-decoration: none; }
  .card:hover { background: #FFF8E1; }
  .card.active { outline: 3px solid #6D4C41; }
  .card strong { display: block; font-size: 32px; line-height: 1.2; }
  .dot { display: inline-block; width: 12px; height: 12px; border-radius: 50%; margin-right: 6px; }

  form { display: flex; flex-wrap: wrap; gap: 12px; margin: 24px 0 16px; }
  input, select, button { font: inherit; min-height: 48px; padding: 0 14px; border-radius: 8px;
                          border: 1px solid #A1887F; background: #fff; color: inherit; }
  input { flex: 1 1 220px; }
  button { background: #6D4C41; color: #fff; border: 0; padding: 0 24px; cursor: pointer; }
  .clear { align-self: center; color: #6D4C41; }

  .table-wrap { overflow-x: auto; }
  table { width: 100%; min-width: 860px; border-collapse: collapse; background: #fff; }
  th { background: #6D4C41; color: #fff; text-align: left; }
  th, td { padding: 12px; border-bottom: 1px solid #FFF1C1; vertical-align: top; }
  .badge { color: #fff; padding: 4px 10px; border-radius: 12px; font-size: 13px; white-space: nowrap; }
  .help { background: #D32F2F; }
  .feed { background: #B45309; }
  .adopt { background: #2E7D32; }
  small { color: #6D4C41; word-break: break-word; }
  .empty { text-align: center; padding: 32px; }
</style>
</head>
<body>
<header>
  <h1>🐾 PawsPin Dashboard</h1>
  <p>Community stray animal reports</p>
</header>
<main>

  <!-- Kad ringkasan: klik untuk filter -->
  <div class="cards">
    <a class="card <?= $category === '' ? 'active' : '' ?>" href="index.php">
      All reports <strong><?= array_sum($counts) ?></strong>
    </a>
    <?php foreach ($counts as $name => $total): ?>
    <a class="card <?= $category === $name ? 'active' : '' ?>" href="?category=<?= urlencode($name) ?>">
      <span class="dot <?= $badges[$name] ?>"></span><?= e($name) ?>
      <strong><?= $total ?></strong>
    </a>
    <?php endforeach; ?>
  </div>

  <!-- Carian dan filter -->
  <form method="get" action="index.php">
    <input type="search" name="q" value="<?= e($search) ?>"
           placeholder="Search name or description" aria-label="Search name or description">
    <select name="category" aria-label="Category">
      <option value="">All categories</option>
      <?php foreach ($badges as $name => $class): ?>
      <option <?= $category === $name ? 'selected' : '' ?>><?= e($name) ?></option>
      <?php endforeach; ?>
    </select>
    <button type="submit">Search</button>
    <?php if ($search !== '' || $category !== ''): ?>
    <a class="clear" href="index.php">Clear</a>
    <?php endif; ?>
  </form>

  <p><?= count($reports) ?> report(s) shown</p>

  <div class="table-wrap">
  <table>
    <tr>
      <th>Username</th><th>Date / Time</th><th>Device / User-agent</th>
      <th>GPS (lat, lng)</th><th>Category</th><th>Description</th>
    </tr>
    <?php if (!$reports): ?>
    <tr><td colspan="6" class="empty">No reports match your search.</td></tr>
    <?php endif; ?>
    <?php foreach ($reports as $r): ?>
    <tr>
      <td><?= e($r['username']) ?></td>
      <td><?= date('d M Y, h:i A', strtotime($r['created_at'])) ?></td>
      <td><?= e($r['device_info']) ?><br><small><?= e($r['user_agent']) ?></small></td>
      <td><a href="https://www.google.com/maps?q=<?= $r['latitude'] ?>,<?= $r['longitude'] ?>" target="_blank"><?= $r['latitude'] ?>, <?= $r['longitude'] ?></a></td>
      <td><span class="badge <?= $badges[$r['category']] ?? '' ?>"><?= e($r['category']) ?></span></td>
      <td><?= e($r['description']) ?></td>
    </tr>
    <?php endforeach; ?>
  </table>
  </div>
</main>
</body>
</html>