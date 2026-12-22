<?php
require __DIR__ . '/config.php';

// Tukar aksara HTML jadi teks biasa (lawan XSS)
function e($text) {
    return htmlspecialchars($text ?? '', ENT_QUOTES, 'UTF-8');
}

$badges = ['Needs Help' => 'help', 'Feeding Spot' => 'feed', 'Up for Adoption' => 'adopt'];
$reports = $conn->query("SELECT * FROM reports ORDER BY created_at DESC, id DESC")
                ->fetch_all(MYSQLI_ASSOC);
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>PawsPin Dashboard</title>
<style>
  body { margin: 0; font-family: "Segoe UI", sans-serif; background: #FFFBF0; color: #3E2723; }
  header { background: #FFC107; padding: 20px 24px; }
  h1 { margin: 0; }
  main { padding: 24px; overflow-x: auto; }
  table { width: 100%; border-collapse: collapse; background: #fff; }
  th { background: #6D4C41; color: #fff; text-align: left; }
  th, td { padding: 12px; border-bottom: 1px solid #FFF1C1; vertical-align: top; }
  .badge { color: #fff; padding: 4px 10px; border-radius: 12px; font-size: 13px; white-space: nowrap; }
  .help { background: #D32F2F; }
  .feed { background: #B45309; }
  .adopt { background: #2E7D32; }
  small { color: #6D4C41; word-break: break-word; }
</style>
</head>
<body>
<header>
  <h1>🐾 PawsPin Dashboard</h1>
  <p><?= count($reports) ?> reports received</p>
</header>
<main>
  <table>
    <tr>
      <th>Username</th><th>Date / Time</th><th>Device / User-agent</th>
      <th>GPS (lat, lng)</th><th>Category</th><th>Description</th>
    </tr>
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
</main>
</body>
</html>