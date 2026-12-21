<?php
require __DIR__ . '/../config.php';
header('Content-Type: application/json; charset=utf-8');

$sql = "SELECT id, username, category, description, latitude, longitude, created_at
        FROM reports
        ORDER BY created_at DESC, id DESC";
$result = $conn->query($sql);

$reports = [];
while ($row = $result->fetch_assoc()) {
    $row['id']        = (int) $row['id'];
    $row['latitude']  = (float) $row['latitude'];
    $row['longitude'] = (float) $row['longitude'];
    $reports[] = $row;
}

echo json_encode($reports, JSON_UNESCAPED_UNICODE);