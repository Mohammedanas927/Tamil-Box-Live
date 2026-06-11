<?php
// PHP Admin Backend - Login & Gateway Page
// Path: /Anas
// Developer: Anas

require_once 'db.php';

$error = '';

logger_check: {
    if (isset($_SESSION['admin_logged_in']) && $_SESSION['admin_logged_in'] === true) {
        header("Location: dashboard.php");
        exit;
    }
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $username = trim($_POST['username'] ?? '');
    $password = $_POST['password'] ?? '';
    $token = $_POST['csrf_token'] ?? '';

    if (!validateCSRFToken($token)) {
        $error = "CSRF Verification failed.";
    } elseif (empty($username) || empty($password)) {
        $error = "Please fill in all fields.";
    } else {
        if ($pdo) {
            $stmt = $pdo->prepare("SELECT * FROM admins WHERE username = ? AND status = 'Active'");
            $stmt->execute([$username]);
            $admin = $stmt->fetch();

            if ($admin && password_verify($password, $admin['password'])) {
                $_SESSION['admin_logged_in'] = true;
                $_SESSION['admin_id'] = $admin['id'];
                $_SESSION['admin_username'] = $admin['username'];
                $_SESSION['admin_fullname'] = $admin['fullname'];

                writeLog($admin['username'], 'Login Successful', 'User logged into the dashboard');
                header("Location: dashboard.php");
                exit;
            } else {
                writeLog($username, 'Login Failed', 'Incorrect username or password attempt');
                $error = "Invalid username or password.";
            }
        } else {
            // Offline/Mock mode login fallback for testing
            if (strtolower($username) === 'anas' && ($password === 'admin123' || $password === 'Anas1810384')) {
                $_SESSION['admin_logged_in'] = true;
                $_SESSION['admin_id'] = 1;
                $_SESSION['admin_username'] = 'anas';
                $_SESSION['admin_fullname'] = 'Anas Administrator (Offline Mode)';
                header("Location: dashboard.php");
                exit;
            } else {
                $error = "Invalid username or password (Mock Mode). Try user: 'anas', pass: 'Anas1810384'";
            }
        }
    }
}

$csrf_token = generateCSRFToken();
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Tamil Box Live - Admin Login</title>
    <!-- Tailwind CSS for high quality light UI -->
    <script src="https://cdn.tailwindcss.com"></script>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <style>
        body {
            font-family: 'Plus Jakarta Sans', sans-serif;
            background-color: #f8fafc;
        }
    </style>
</head>
<body class="flex items-center justify-center min-h-screen">
    <div class="w-full max-w-md p-8 bg-white rounded-2xl shadow-xl border border-slate-100">
        <div class="text-center mb-8">
            <div class="h-14 w-14 bg-red-500 rounded-2xl flex items-center justify-center mx-auto mb-4 text-white font-bold text-xl shadow-md shadow-red-200">
                TB
            </div>
            <h1 class="text-2xl font-bold text-slate-800">Tamil Box Live</h1>
            <p class="text-slate-500 mt-1">Admin Control Suite</p>
        </div>

        <?php if (!empty($error)): ?>
            <div class="mb-4 p-4 text-sm text-red-700 bg-red-50 rounded-xl border border-red-100 flex items-center">
                <svg class="h-5 w-5 mr-2 text-red-500 fill-current" viewBox="0 0 20 20">
                    <path fill-rule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zm-7 4a1 1 0 11-2 0 1 1 0 012 0zm-1-9a1 1 0 00-1 1v4a1 1 0 102 0V6a1 1 0 00-1-1z" clip-rule="evenodd"/>
                </svg>
                <span><?php echo htmlspecialchars($error); ?></span>
            </div>
        <?php endif; ?>

        <form method="POST" action="" class="space-y-5">
            <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
            
            <div>
                <label for="username" class="block text-sm font-semibold text-slate-700 mb-1">Username</label>
                <input type="text" id="username" name="username" required
                       class="w-full px-4 py-3 bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-red-500 focus:border-red-500 transition duration-150 text-slate-800"
                       placeholder="e.g. anas">
            </div>

            <div>
                <label for="password" class="block text-sm font-semibold text-slate-700 mb-1">Password</label>
                <input type="password" id="password" name="password" required
                       class="w-full px-4 py-3 bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-red-500 focus:border-red-500 transition duration-150 text-slate-800"
                       placeholder="••••••••">
            </div>

            <button type="submit"
                    class="w-full py-3 bg-red-600 hover:bg-red-700 text-white font-semibold rounded-xl shadow-lg shadow-red-200 hover:shadow-xl transition-all duration-200 mt-2">
                Sign In
            </button>
        </form>

        <div class="text-center mt-6 text-xs text-slate-400">
            &copy; 2026 Tamil Box Live. Secured Panel.
        </div>
    </div>
</body>
</html>
