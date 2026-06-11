<?php
// PHP Admin Backend - Safe Logout Page
// Location: /Anas/logout.php
// Developer: Anas

require_once 'db.php';

if (isset($_SESSION['admin_username'])) {
    writeLog($_SESSION['admin_username'], 'Logout Successful', 'Administrator logged out of session');
}

$_SESSION = [];
if (ini_get("session.use_cookies")) {
    $params = session_get_cookie_params();
    setcookie(session_name(), '', time() - 42000,
        $params["path"], $params["domain"],
        $params["secure"], $params["httponly"]
    );
}
session_destroy();

header("Location: index.php");
exit;
?>
