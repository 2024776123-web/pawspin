<?php
// Templat tetapan. Salin fail ini dan namakan semula sebagai config.php
$host = 'localhost';
$user = 'root';
$pass = 'ISI_PASSWORD_DATABASE';
$db   = 'pawspin';

mysqli_report(MYSQLI_REPORT_ERROR | MYSQLI_REPORT_STRICT);

try {
    $conn = new mysqli($host, $user, $pass, $db);
    $conn->set_charset('utf8mb4');
} catch (mysqli_sql_exception $e) {
    http_response_code(500);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(['success' => false, 'message' => 'Database connection failed']);
    exit;
}