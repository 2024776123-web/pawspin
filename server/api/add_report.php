<?php
require __DIR__ . '/../config.php';
header('Content-Type: application/json; charset=utf-8');

// 1. Terima POST sahaja
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(['success' => false, 'message' => 'Use POST']);
    exit;
}

// 2. Ambil data dari borang
$username    = trim($_POST['username'] ?? '');
$category    = trim($_POST['category'] ?? '');
$description = trim($_POST['description'] ?? '');
$latitude    = filter_var($_POST['latitude'] ?? '', FILTER_VALIDATE_FLOAT);
$longitude   = filter_var($_POST['longitude'] ?? '', FILTER_VALIDATE_FLOAT);
$deviceInfo  = trim($_POST['device_info'] ?? '');
$userAgent   = $_SERVER['HTTP_USER_AGENT'] ?? '';

// 3. Validasi
$categories = ['Needs Help', 'Feeding Spot', 'Up for Adoption'];
$errors = [];

if ($username === '' || mb_strlen($username) > 100) {
    $errors[] = 'username is required (max 100 characters)';
}
if (!in_array($category, $categories, true)) {
    $errors[] = 'category must be Needs Help, Feeding Spot or Up for Adoption';
}
if ($description === '') {
    $errors[] = 'description is required';
}
if ($latitude === false || $latitude < -90 || $latitude > 90) {
    $errors[] = 'latitude is invalid';
}
if ($longitude === false || $longitude < -180 || $longitude > 180) {
    $errors[] = 'longitude is invalid';
}

if ($errors) {
    http_response_code(400);
    echo json_encode(['success' => false, 'message' => implode('; ', $errors)]);
    exit;
}

// 4. Cut teks panjang supaya muat dalam lajur VARCHAR(255)
$userAgent  = mb_substr($userAgent, 0, 255);
$deviceInfo = mb_substr($deviceInfo, 0, 255);

// 5. Save guna prepared statement
try {
    $stmt = $conn->prepare(
        "INSERT INTO reports (username, category, description, latitude, longitude, user_agent, device_info)
         VALUES (?, ?, ?, ?, ?, ?, ?)"
    );
    $stmt->bind_param('sssddss', $username, $category, $description,
                      $latitude, $longitude, $userAgent, $deviceInfo);
    $stmt->execute();
} catch (mysqli_sql_exception $e) {
    http_response_code(500);
    echo json_encode(['success' => false, 'message' => 'Could not save report']);
    exit;
}

http_response_code(201);
echo json_encode(['success' => true, 'message' => 'Report saved', 'id' => $stmt->insert_id]);