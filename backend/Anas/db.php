<?php
// PHP Admin Backend - Database Configuration & Helpers
// Developer: Anas
// Security: PDO Prepared Statements, Session Protection, CSRF Defense

if (session_status() == PHP_SESSION_NONE) {
    session_start();
}

define('DB_HOST', 'localhost');
define('DB_USER', 'root');
define('DB_PASS', '');
define('DB_NAME', 'tamil_box_live');

try {
    $pdo = new PDO("mysql:host=" . DB_HOST . ";dbname=" . DB_NAME . ";charset=utf8mb4", DB_USER, DB_PASS, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);
} catch (PDOException $e) {
    // Graceful fallback for local development or if DB is unset - allows mock run
    $pdo = null;
}

// Write Activity Log
function writeLog($username, $action, $details = "") {
    global $pdo;
    if (!$pdo) return;
    try {
        $stmt = $pdo->prepare("INSERT INTO logs (username, action, details, ip_address) VALUES (?, ?, ?, ?)");
        $ip = $_SERVER['REMOTE_ADDR'] ?? '127.0.0.1';
        $stmt->execute([$username, $action, $details, $ip]);
    } catch (Exception $e) {
        // Suppress logging failures
    }
}

// Generate CSRF Token
function generateCSRFToken() {
    if (empty($_SESSION['csrf_token'])) {
        $_SESSION['csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['csrf_token'];
}

// Validate CSRF Token
function validateCSRFToken($token) {
    return isset($_SESSION['csrf_token']) && hash_equals($_SESSION['csrf_token'], $token);
}

// Automatically regenerate the static JSON files so that they are served blazing fast
function regenerateJSONAPIs() {
    global $pdo;
    if (!$pdo) return false;

    $apiDir = dirname(__DIR__) . '/api';
    if (!is_dir($apiDir)) {
        mkdir($apiDir, 0755, true);
    }

    try {
        // 1. Categories
        $categories = $pdo->query("SELECT id, name, slug, type FROM categories WHERE status = 'Active'")->fetchAll();
        file_put_contents($apiDir . '/categories.json', json_encode($categories, JSON_PRETTY_PRINT));

        // 2. Channels
        $channels = $pdo->query("
            SELECT c.id, c.name, c.description, c.logo_url, c.stream_type, c.stream_url, c.drm_key_id, c.drm_key, 
                   cat.name AS category, c.status
            FROM channels c
            LEFT JOIN categories cat ON c.category_id = cat.id
            WHERE c.status = 'Active'
            ORDER BY c.name ASC
        ")->fetchAll();
        file_put_contents($apiDir . '/channels.json', json_encode($channels, JSON_PRETTY_PRINT));

        // 3. Movies
        $movies = $pdo->query("
            SELECT m.id, m.name, m.description, m.poster_url, m.video_url, m.format, 
                   cat.name AS category, m.release_year, m.status
            FROM movies m
            LEFT JOIN categories cat ON m.category_id = cat.id
            WHERE m.status = 'Active'
            ORDER BY m.id DESC
        ")->fetchAll();
        file_put_contents($apiDir . '/movies.json', json_encode($movies, JSON_PRETTY_PRINT));

        // 4. Banners
        $banners = $pdo->query("SELECT id, title, subtitle, image_url, action_type, action_id, external_url FROM banners WHERE status = 'Active'")->fetchAll();
        file_put_contents($apiDir . '/banner.json', json_encode($banners, JSON_PRETTY_PRINT));

        return true;
    } catch (Exception $e) {
        return false;
    }
}
?>
