<?php
// PHP Admin Backend - Dashboard Control Panel
// Location: /Anas/dashboard.php
// Developer: Anas

require_once 'db.php';

// Auth Protection
if (!isset($_SESSION['admin_logged_in']) || $_SESSION['admin_logged_in'] !== true) {
    header("Location: index.php");
    exit;
}

$username = $_SESSION['admin_username'];
$fullname = $_SESSION['admin_fullname'];
$msg = $_SESSION['action_message'] ?? '';
$error = $_SESSION['action_error'] ?? '';
unset($_SESSION['action_message'], $_SESSION['action_error']);

// Generate sample mock data in session if MySQL is not available, so the client has immediate working endpoints
if (!$pdo) {
    if (!isset($_SESSION['mock_channels'])) {
        $_SESSION['mock_categories'] = [
            ['id' => 1, 'name' => 'Live TV', 'slug' => 'live-tv', 'type' => 'LiveTV', 'status' => 'Active'],
            ['id' => 2, 'name' => 'Movies', 'slug' => 'movies', 'type' => 'Movie', 'status' => 'Active'],
            ['id' => 3, 'name' => 'Sports', 'slug' => 'sports', 'type' => 'LiveTV', 'status' => 'Active'],
            ['id' => 4, 'name' => 'News', 'slug' => 'news', 'type' => 'LiveTV', 'status' => 'Active']
        ];
        $_SESSION['mock_channels'] = [
            [
                'id' => 1, 'name' => 'Sun TV HD', 'description' => 'Sun TV is a premier Tamil entertainment channel.',
                'logo_url' => 'https://upload.wikimedia.org/wikipedia/commons/f/f5/Sun_TV_Network_Logo.svg',
                'stream_type' => 'HLS', 'stream_url' => 'https://cph-p2p-msl.akamaized.net/hls/live/2000341/test/master.m3u8',
                'drm_key_id' => '', 'drm_key' => '', 'category' => 'Live TV', 'status' => 'Active'
            ],
            [
                'id' => 2, 'name' => 'Direct Stream (DASH MPD)', 'description' => 'Tears of Steel Dash Stream for player testing.',
                'logo_url' => 'https://img.youtube.com/vi/aqz-KE-bpKQ/maxresdefault.jpg',
                'stream_type' => 'DASH', 'stream_url' => 'https://rdmedia.bbc.co.uk/testcard/vod/manifests/avc-utf8.mpd',
                'drm_key_id' => '', 'drm_key' => '', 'category' => 'Live TV', 'status' => 'Active'
            ],
            [
                'id' => 3, 'name' => 'Star Sports Tamil', 'description' => 'Live Cricket & sports coverages in Tamil language.',
                'logo_url' => 'https://upload.wikimedia.org/wikipedia/commons/e/ee/Star_Sports_logo.svg',
                'stream_type' => 'HLS', 'stream_url' => 'https://demo.unified-streaming.com/k8s/live/stable/sintel.smil/master.m3u8',
                'drm_key_id' => '', 'drm_key' => '', 'category' => 'Sports', 'status' => 'Active'
            ]
        ];
        $_SESSION['mock_movies'] = [
            [
                'id' => 1, 'name' => 'Sintel Adventure', 'description' => 'An open-source VOD animated film, beautifully produced.',
                'poster_url' => 'https://durian.blender.org/wp-content/uploads/2010/10/sintel_poster_v2_small.jpg',
                'video_url' => 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4',
                'format' => 'MP4', 'category' => 'Movies', 'release_year' => 2010, 'status' => 'Active'
            ],
            [
                'id' => 2, 'name' => 'Tears of Steel VOD', 'description' => 'A sci-fi CGI film showcasing visual effects pipeline.',
                'poster_url' => 'https://mango.blender.org/wp-content/uploads/2012/09/tears_of_steel_poster-344x500.jpg',
                'video_url' => 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4',
                'format' => 'MP4', 'category' => 'Movies', 'release_year' => 2012, 'status' => 'Active'
            ]
        ];
        $_SESSION['mock_banners'] = [
            [
                'id' => 1, 'title' => 'Mega Blockbuster Sintel', 'subtitle' => 'Watch the highest rated Tamil dubbed movie of the week.',
                'image_url' => 'https://durian.blender.org/wp-content/uploads/2010/10/sintel_poster_v2_small.jpg',
                'action_type' => 'Movie', 'action_id' => 1, 'external_url' => ''
            ]
        ];
        $_SESSION['mock_logs'] = [
            ['id' => 1, 'username' => 'system', 'action' => 'Database Fallback Init', 'details' => 'Initialized session-based mock data successfully', 'ip_address' => '127.0.0.1', 'created_at' => date('Y-m-d H:i:s')]
        ];

        // Generate JSON files mock directory
        $apiDir = dirname(__DIR__) . '/api';
        if (!is_dir($apiDir)) {
            mkdir($apiDir, 0755, true);
        }
        file_put_contents($apiDir . '/categories.json', json_encode($_SESSION['mock_categories'], JSON_PRETTY_PRINT));
        file_put_contents($apiDir . '/channels.json', json_encode($_SESSION['mock_channels'], JSON_PRETTY_PRINT));
        file_put_contents($apiDir . '/movies.json', json_encode($_SESSION['mock_movies'], JSON_PRETTY_PRINT));
        file_put_contents($apiDir . '/banner.json', json_encode($_SESSION['mock_banners'], JSON_PRETTY_PRINT));
    }
}

// Post Actions (CRUD Router)
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = $_POST['action'] ?? '';
    $token = $_POST['csrf_token'] ?? '';

    if (!validateCSRFToken($token)) {
        $_SESSION['action_error'] = "CSRF Token Validation Failed.";
        header("Location: dashboard.php");
        exit;
    }

    // Helper uploader
    function uploadAsset($fileField, $defaultVal = '') {
        if (!empty($_FILES[$fileField]['name'])) {
            $targetDir = dirname(__DIR__) . "/uploads/";
            if (!is_dir($targetDir)) {
                mkdir($targetDir, 0755, true);
            }
            $fileName = time() . "_" . basename($_FILES[$fileField]['name']);
            $targetFilePath = $targetDir . $fileName;
            if (move_uploaded_file($_FILES[$fileField]['tmp_name'], $targetFilePath)) {
                return "/uploads/" . $fileName;
            }
        }
        return $defaultVal;
    }

    // 1. ADD CHANNEL
    if ($action === 'add_channel') {
        $cName = trim($_POST['name'] ?? '');
        $cDesc = trim($_POST['description'] ?? '');
        $cType = $_POST['stream_type'] ?? 'HLS';
        $cUrl = trim($_POST['stream_url'] ?? '');
        $cDrmId = trim($_POST['drm_key_id'] ?? '');
        $cDrmKey = trim($_POST['drm_key'] ?? '');
        $cCat = intval($_POST['category_id'] ?? 0);
        $cStatus = $_POST['status'] ?? 'Active';
        $cLogo = uploadAsset('logo_file');
        if (empty($cLogo)) {
            $cLogo = trim($_POST['logo_url'] ?? '');
        }

        if ($pdo) {
            try {
                $stmt = $pdo->prepare("INSERT INTO channels (name, description, logo_url, stream_type, stream_url, drm_key_id, drm_key, category_id, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
                $stmt->execute([$cName, $cDesc, $cLogo, $cType, $cUrl, $cDrmId, $cDrmKey, $cCat === 0 ? null : $cCat, $cStatus]);
                regenerateJSONAPIs();
                writeLog($username, 'Add Channel', "Channel '$cName' added successfully");
                $_SESSION['action_message'] = "Channel '$cName' added successfully!";
            } catch (Exception $e) {
                $_SESSION['action_error'] = "Database Error: " . $e->getMessage();
            }
        } else {
            // Mock addition
            $newId = count($_SESSION['mock_channels']) + 1;
            $catName = 'Live TV';
            foreach($_SESSION['mock_categories'] as $cat) {
                if ($cat['id'] == $cCat) { $catName = $cat['name']; break; }
            }
            $_SESSION['mock_channels'][] = [
                'id' => $newId, 'name' => $cName, 'description' => $cDesc, 'logo_url' => $cLogo ?: 'https://images.unsplash.com/photo-1542204172-e7052809a850?w=120',
                'stream_type' => $cType, 'stream_url' => $cUrl, 'drm_key_id' => $cDrmId, 'drm_key' => $cDrmKey, 'category' => $catName, 'status' => $cStatus
            ];
            file_put_contents(dirname(__DIR__) . '/api/channels.json', json_encode($_SESSION['mock_channels'], JSON_PRETTY_PRINT));
            $_SESSION['action_message'] = "Channel '$cName' added in Mock Mode!";
        }
    }

    // 2. DELETE CHANNEL
    if ($action === 'delete_channel') {
        $cId = intval($_POST['id'] ?? 0);
        if ($pdo) {
            $stmt = $pdo->prepare("DELETE FROM channels WHERE id = ?");
            $stmt->execute([$cId]);
            regenerateJSONAPIs();
            writeLog($username, 'Delete Channel', "Channel ID: $cId deleted");
            $_SESSION['action_message'] = "Channel deleted successfully!";
        } else {
            $_SESSION['mock_channels'] = array_filter($_SESSION['mock_channels'], function($ch) use ($cId) {
                return $ch['id'] !== $cId;
            });
            $_SESSION['mock_channels'] = array_values($_SESSION['mock_channels']);
            file_put_contents(dirname(__DIR__) . '/api/channels.json', json_encode($_SESSION['mock_channels'], JSON_PRETTY_PRINT));
            $_SESSION['action_message'] = "Channel deleted inside Mock Session!";
        }
    }

    // 3. ADD MOVIE
    if ($action === 'add_movie') {
        $mName = trim($_POST['name'] ?? '');
        $mDesc = trim($_POST['description'] ?? '');
        $mFormat = $_POST['format'] ?? 'MP4';
        $mUrl = trim($_POST['video_url'] ?? '');
        $mCat = intval($_POST['category_id'] ?? 0);
        $mYear = intval($_POST['release_year'] ?? date('Y'));
        $mStatus = $_POST['status'] ?? 'Active';
        $mPoster = uploadAsset('poster_file');
        if (empty($mPoster)) {
            $mPoster = trim($_POST['poster_url'] ?? '');
        }

        if ($pdo) {
            try {
                $stmt = $pdo->prepare("INSERT INTO movies (name, description, poster_url, video_url, format, category_id, release_year, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
                $stmt->execute([$mName, $mDesc, $mPoster, $mUrl, $mFormat, $mCat === 0 ? null : $mCat, $mYear, $mStatus]);
                regenerateJSONAPIs();
                writeLog($username, 'Add Movie', "Movie '$mName' added");
                $_SESSION['action_message'] = "Movie '$mName' added successfully!";
            } catch (Exception $e) {
                $_SESSION['action_error'] = "Database Error: " . $e->getMessage();
            }
        } else {
            $newId = count($_SESSION['mock_movies']) + 1;
            $catName = 'Movies';
            foreach($_SESSION['mock_categories'] as $cat) {
                if ($cat['id'] == $mCat) { $catName = $cat['name']; break; }
            }
            $_SESSION['mock_movies'][] = [
                'id' => $newId, 'name' => $mName, 'description' => $mDesc, 'poster_url' => $mPoster ?: 'https://images.unsplash.com/photo-1542204172-e7052809a850?w=120',
                'video_url' => $mUrl, 'format' => $mFormat, 'category' => $catName, 'release_year' => $mYear, 'status' => $mStatus
            ];
            file_put_contents(dirname(__DIR__) . '/api/movies.json', json_encode($_SESSION['mock_movies'], JSON_PRETTY_PRINT));
            $_SESSION['action_message'] = "Movie '$mName' added in Mock Mode!";
        }
    }

    // 4. DELETE MOVIE
    if ($action === 'delete_movie') {
        $mId = intval($_POST['id'] ?? 0);
        if ($pdo) {
            $stmt = $pdo->prepare("DELETE FROM movies WHERE id = ?");
            $stmt->execute([$mId]);
            regenerateJSONAPIs();
            writeLog($username, 'Delete Movie', "Movie ID: $mId deleted");
            $_SESSION['action_message'] = "Movie deleted successfully!";
        } else {
            $_SESSION['mock_movies'] = array_filter($_SESSION['mock_movies'], function($mv) use ($mId) {
                return $mv['id'] !== $mId;
            });
            $_SESSION['mock_movies'] = array_values($_SESSION['mock_movies']);
            file_put_contents(dirname(__DIR__) . '/api/movies.json', json_encode($_SESSION['mock_movies'], JSON_PRETTY_PRINT));
            $_SESSION['action_message'] = "Movie deleted inside Mock Session!";
        }
    }

    // 5. REGENERATE APIs MANUAL
    if ($action === 'refresh_apis') {
        if ($pdo) {
            regenerateJSONAPIs();
            writeLog($username, 'Manual API Regenerate', 'Regenerated static client JSON files');
            $_SESSION['action_message'] = "Static JSON APIs rebuilt successfully!";
        } else {
            $_SESSION['action_message'] = "API Rebuilt fallback finished (Mock Mode).";
        }
    }

    // 6. SQL BACKUP
    if ($action === 'backup_db') {
        if ($pdo) {
            $backupFile = dirname(__DIR__) . "/backup_" . time() . ".sql";
            // Simple PHP structure backup
            $tables = ['admins', 'categories', 'channels', 'movies', 'banners', 'logs'];
            $output = "-- Tamil Box DB Backup\n\n";
            foreach($tables as $t) {
                $output .= "DROP TABLE IF EXISTS `$t`;\n";
                $row = $pdo->query("SHOW CREATE TABLE `$t`")->fetch();
                $output .= $row['Create Table'] . ";\n\n";
                
                $data = $pdo->query("SELECT * FROM `$t`")->fetchAll();
                foreach($data as $rowD) {
                    $cols = array_map(function($k) { return "`$k`"; }, array_keys($rowD));
                    $vals = array_map(function($v) use ($pdo) { 
                        return is_null($v) ? 'NULL' : $pdo->quote($v); 
                    }, array_values($rowD));
                    $output .= "INSERT INTO `$t` (" . implode(', ', $cols) . ") VALUES (" . implode(', ', $vals) . ");\n";
                }
                $output .= "\n";
            }
            file_put_contents($backupFile, $output);
            writeLog($username, 'Backup Database', "Database structure dumped to file: " . basename($backupFile));
            $_SESSION['action_message'] = "Database Backup Created: " . basename($backupFile);
        } else {
            $_SESSION['action_error'] = "Database connections are currently absent. Backup unavailable.";
        }
    }

    header("Location: dashboard.php");
    exit;
}

$csrf_token = generateCSRFToken();

// Load Display Elements
if ($pdo) {
    $categories = $pdo->query("SELECT * FROM categories")->fetchAll();
    $channelsCount = $pdo->query("SELECT COUNT(*) FROM channels")->fetchColumn();
    $moviesCount = $pdo->query("SELECT COUNT(*) FROM movies")->fetchColumn();
    $categoriesCount = count($categories);
    $logsCount = $pdo->query("SELECT COUNT(*) FROM logs")->fetchColumn();

    $channelsList = $pdo->query("
        SELECT c.*, cat.name AS category_name 
        FROM channels c
        LEFT JOIN categories cat ON c.category_id = cat.id
        ORDER BY c.id DESC
    ")->fetchAll();

    $moviesList = $pdo->query("
        SELECT m.*, cat.name AS category_name
        FROM movies m
        LEFT JOIN categories cat ON m.category_id = cat.id
        ORDER BY m.id DESC
    ")->fetchAll();

    $logsList = $pdo->query("SELECT * FROM logs ORDER BY id DESC LIMIT 50")->fetchAll();
} else {
    // Falls back to memory-based list for viewing and testing
    $categories = $_SESSION['mock_categories'];
    $channelsCount = count($_SESSION['mock_channels']);
    $moviesCount = count($_SESSION['mock_movies']);
    $categoriesCount = count($_SESSION['mock_categories']);
    $logsCount = count($_SESSION['mock_logs']);
    $channelsList = $_SESSION['mock_channels'];
    $moviesList = $_SESSION['mock_movies'];
    $logsList = $_SESSION['mock_logs'];
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Tamil Box Live - Security Control Suite</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <style>
        body { font-family: 'Plus Jakarta Sans', sans-serif; background-color: #f8fafc; }
    </style>
</head>
<body class="min-h-screen">
    <!-- Header -->
    <header class="bg-white border-b border-slate-100 py-4 px-6 sticky top-0 z-40 shadow-sm flex justify-between items-center">
        <div class="flex items-center space-x-3">
            <div class="h-10 w-10 bg-red-600 rounded-xl flex items-center justify-center text-white font-bold shadow-md shadow-red-100">TB</div>
            <div>
                <h1 class="text-lg font-bold text-slate-800">Tamil Box Live</h1>
                <p class="text-xs text-slate-400">Admin Control Center</p>
            </div>
        </div>
        <div class="flex items-center space-x-4">
            <span class="text-sm font-medium text-slate-600">Welcome, <strong class="text-red-600"><?php echo htmlspecialchars($fullname); ?></strong></span>
            <a href="logout.php" class="px-4 py-2 border border-slate-200 text-slate-500 rounded-lg hover:bg-slate-50 hover:text-red-600 transition text-sm font-semibold">Logout</a>
        </div>
    </header>

    <div class="max-w-7xl mx-auto py-8 px-6">
        <!-- Message Banners -->
        <?php if (!empty($msg)): ?>
            <div class="mb-6 p-4 text-sm text-green-700 bg-green-50 rounded-xl border border-green-100 flex items-center">
                <svg class="h-5 w-5 mr-2 text-green-500 fill-current" viewBox="0 0 20 20">
                    <path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clip-rule="evenodd"/>
                </svg>
                <span><?php echo htmlspecialchars($msg); ?></span>
            </div>
        <?php endif; ?>
        <?php if (!empty($error)): ?>
            <div class="mb-6 p-4 text-sm text-red-700 bg-red-50 rounded-xl border border-red-100 flex items-center">
                <svg class="h-5 w-5 mr-2 text-red-500 fill-current" viewBox="0 0 20 20">
                    <path fill-rule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zm-7 4a1 1 0 11-2 0 1 1 0 012 0zm-1-9a1 1 0 00-1 1v4a1 1 0 102 0V6a1 1 0 00-1-1z" clip-rule="evenodd"/>
                </svg>
                <span><?php echo htmlspecialchars($error); ?></span>
            </div>
        <?php endif; ?>

        <!-- Stat Cards -->
        <div class="grid grid-cols-1 md:grid-cols-4 gap-6 mb-8">
            <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                <div class="flex justify-between items-center">
                    <span class="text-slate-400 font-semibold text-sm">Live Channels</span>
                    <span class="px-2.5 py-1 text-xs bg-red-50 text-red-600 font-bold rounded-lg">LIVE</span>
                </div>
                <h3 class="text-3xl font-bold mt-2 text-slate-800"><?php echo $channelsCount; ?></h3>
            </div>
            <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                <div class="flex justify-between items-center">
                    <span class="text-slate-400 font-semibold text-sm">VOD Movies</span>
                    <span class="px-2.5 py-1 text-xs bg-blue-50 text-blue-600 font-bold rounded-lg">VOD</span>
                </div>
                <h3 class="text-3xl font-bold mt-2 text-slate-800"><?php echo $moviesCount; ?></h3>
            </div>
            <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                <div class="flex justify-between items-center">
                    <span class="text-slate-400 font-semibold text-sm">Categories</span>
                    <span class="px-2.5 py-1 text-xs bg-emerald-50 text-emerald-600 font-bold rounded-lg">GENRE</span>
                </div>
                <h3 class="text-3xl font-bold mt-2 text-slate-800"><?php echo $categoriesCount; ?></h3>
            </div>
            <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                <div class="flex justify-between items-center">
                    <span class="text-slate-400 font-semibold text-sm">Security Logs</span>
                    <span class="px-2.5 py-1 text-xs bg-amber-50 text-amber-600 font-bold rounded-lg">LOGS</span>
                </div>
                <h3 class="text-3xl font-bold mt-2 text-slate-800"><?php echo $logsCount; ?></h3>
            </div>
        </div>

        <!-- System Actions Bar -->
        <div class="bg-white p-4 rounded-xl border border-slate-100 shadow-sm mb-8 flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
                <h2 class="text-sm font-bold text-slate-700">Quick Actions</h2>
                <p class="text-xs text-slate-400">Trigger API builds, backups, or security exports</p>
            </div>
            <div class="flex space-x-3">
                <form method="POST" action="" class="inline">
                    <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                    <button type="submit" name="action" value="refresh_apis" class="px-4 py-2 text-sm font-semibold bg-red-600 text-white rounded-lg hover:bg-red-700 transition">
                        Force Rebuild static APIs (.json)
                    </button>
                </form>
                <form method="POST" action="" class="inline">
                    <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                    <button type="submit" name="action" value="backup_db" class="px-4 py-2 text-sm font-semibold border border-slate-200 text-slate-600 rounded-lg hover:bg-slate-50 transition">
                        Export SQL Dump Backup
                    </button>
                </form>
            </div>
        </div>

        <!-- Management Sections -->
        <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <!-- 1. ADD / EDIT FORMS -->
            <div class="space-y-8 lg:col-span-1">
                <!-- Add Channel -->
                <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                    <h3 class="text-lg font-bold text-slate-800 mb-4 pb-2 border-b border-slate-100 flex items-center">
                        <span class="h-6 w-6 rounded-md bg-red-50 text-red-600 font-bold flex items-center justify-center mr-2 text-xs">+</span>
                        Add Live Channel
                    </h3>
                    <form method="POST" action="" enctype="multipart/form-data" class="space-y-4">
                        <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                        <input type="hidden" name="action" value="add_channel">
                        
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Name</label>
                            <input type="text" name="name" required class="w-full px-3 py-2 border rounded-lg text-sm bg-slate-50 focus:ring-1 focus:ring-red-500">
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Description</label>
                            <textarea name="description" rows="2" class="w-full px-3 py-2 border rounded-lg text-sm bg-slate-50 focus:ring-1 focus:ring-red-500"></textarea>
                        </div>
                        <div class="grid grid-cols-2 gap-3">
                            <div>
                                <label class="block text-xs font-semibold text-slate-500 mb-1">Type</label>
                                <select name="stream_type" class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                                    <option value="HLS">HLS (.m3u8)</option>
                                    <option value="MPEG-TS">MPEG-TS (.ts)</option>
                                    <option value="DASH">DASH (.mpd)</option>
                                    <option value="DASH_DRM">DASH DRM (+Keys)</option>
                                    <option value="MP4">MP4 Video</option>
                                    <option value="MKV">MKV Video</option>
                                </select>
                            </div>
                            <div>
                                <label class="block text-xs font-semibold text-slate-500 mb-1">Category</label>
                                <select name="category_id" class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                                    <?php foreach($categories as $cat): ?>
                                        <option value="<?php echo $cat['id']; ?>"><?php echo htmlspecialchars($cat['name']); ?></option>
                                    <?php end0: foreach($categories as $cat): ?><?php endforeach; ?>
                                </select>
                            </div>
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Stream URL</label>
                            <input type="url" name="stream_url" required placeholder="https://..." class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                        </div>
                        <div class="p-3 bg-red-50 rounded-xl space-y-2 border border-red-100">
                            <span class="text-[10px] font-bold text-red-800 tracking-wide uppercase">DRM Configuration (Optional)</span>
                            <div class="grid grid-cols-2 gap-2">
                                <div>
                                    <label class="block text-[10px] font-bold text-slate-500">DRM Key ID</label>
                                    <input type="text" name="drm_key_id" placeholder="hex key id..." class="w-full px-2 py-1.5 text-xs border rounded bg-white">
                                </div>
                                <div>
                                    <label class="block text-[10px] font-bold text-slate-500">DRM Key</label>
                                    <input type="text" name="drm_key" placeholder="hex key..." class="w-full px-2 py-1.5 text-xs border rounded bg-white">
                                </div>
                            </div>
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Logo Placement</label>
                            <div class="flex items-center space-x-2">
                                <input type="url" name="logo_url" placeholder="or enter logo URL..." class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                                <label class="cursor-pointer bg-slate-100 border px-3 py-2 rounded-lg text-[10px] font-semibold text-slate-600 hover:bg-slate-200">
                                    Upload
                                    <input type="file" name="logo_file" accept="image/*" class="hidden">
                                </label>
                            </div>
                        </div>
                        <button type="submit" class="w-full py-2.5 bg-red-600 text-white font-bold rounded-lg hover:bg-red-700 transition text-sm">
                            Add Channel
                        </button>
                    </form>
                </div>

                <!-- Add Movie -->
                <div class="bg-white p-6 rounded-2xl border border-slate-100 shadow-sm">
                    <h3 class="text-lg font-bold text-slate-800 mb-4 pb-2 border-b border-slate-100 flex items-center">
                        <span class="h-6 w-6 rounded-md bg-blue-50 text-blue-600 font-bold flex items-center justify-center mr-2 text-xs">+</span>
                        Add VOD Movie
                    </h3>
                    <form method="POST" action="" enctype="multipart/form-data" class="space-y-4">
                        <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                        <input type="hidden" name="action" value="add_movie">
                        
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Movie title</label>
                            <input type="text" name="name" required class="w-full px-3 py-2 border rounded-lg text-sm bg-slate-50">
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Story Line</label>
                            <textarea name="description" rows="2" class="w-full px-3 py-2 border rounded-lg text-sm bg-slate-50"></textarea>
                        </div>
                        <div class="grid grid-cols-3 gap-2">
                            <div>
                                <label class="block text-xs font-semibold text-slate-500 mb-1">Format</label>
                                <select name="format" class="w-full px-1.5 py-2 border rounded-lg text-xs bg-slate-50">
                                    <option value="MP4">MP4</option>
                                    <option value="MKV">MKV</option>
                                    <option value="HLS">HLS (.m3u8)</option>
                                    <option value="DASH">DASH</option>
                                </select>
                            </div>
                            <div>
                                <label class="block text-xs font-semibold text-slate-500 mb-1">Year</label>
                                <input type="number" name="release_year" value="<?php echo date('Y'); ?>" class="w-full px-1.5 py-2 border rounded-lg text-xs bg-slate-50">
                            </div>
                            <div>
                                <label class="block text-xs font-semibold text-slate-500 mb-1">Category</label>
                                <select name="category_id" class="w-full px-1.5 py-2 border rounded-lg text-xs bg-slate-50">
                                    <?php foreach($categories as $cat): ?>
                                        <option value="<?php echo $cat['id']; ?>"><?php echo htmlspecialchars($cat['name']); ?></option>
                                    <?php end1: foreach($categories as $cat): ?><?php endforeach; ?>
                                </select>
                            </div>
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Video Source URL</label>
                            <input type="url" name="video_url" required placeholder="https://..." class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                        </div>
                        <div>
                            <label class="block text-xs font-semibold text-slate-500 mb-1">Poster Placement</label>
                            <div class="flex items-center space-x-2">
                                <input type="url" name="poster_url" placeholder="or poster URL..." class="w-full px-3 py-2 border rounded-lg text-xs bg-slate-50">
                                <label class="cursor-pointer bg-slate-100 border px-3 py-2 rounded-lg text-[10px] font-semibold text-slate-600 hover:bg-slate-200">
                                    Upload
                                    <input type="file" name="poster_file" accept="image/*" class="hidden">
                                </label>
                            </div>
                        </div>
                        <button type="submit" class="w-full py-2.5 bg-blue-600 text-white font-bold rounded-lg hover:bg-blue-700 transition text-sm">
                            Add Movie
                        </button>
                    </form>
                </div>
            </div>

            <!-- 2. DATA LISTS -->
            <div class="lg:col-span-2 space-y-8">
                <!-- Channels List -->
                <div class="bg-white rounded-2xl border border-slate-100 shadow-sm p-6">
                    <h3 class="text-base font-bold text-slate-800 mb-4">Manage Live Channels</h3>
                    <div class="overflow-x-auto">
                        <table class="w-full text-left text-sm text-slate-600">
                            <thead>
                                <tr class="border-b text-xs text-slate-400">
                                    <th class="pb-3 font-semibold">Channel</th>
                                    <th class="pb-3 font-semibold">Format/Type</th>
                                    <th class="pb-3 font-semibold">Category</th>
                                    <th class="pb-3 font-semibold text-right">Actions</th>
                                </tr>
                            </thead>
                            <tbody class="divide-y divide-slate-50">
                                <?php if (empty($channelsList)): ?>
                                    <tr>
                                        <td colspan="4" class="py-4 text-center text-slate-400 text-sm">No live channels in database.</td>
                                    </tr>
                                <?php else: ?>
                                    <?php foreach ($channelsList as $ch): ?>
                                        <tr>
                                            <td class="py-3 flex items-center space-x-3">
                                                <img class="h-8 w-8 rounded-lg object-contain border bg-slate-50" src="<?php echo htmlspecialchars($ch['logo_url']); ?>" onerror="this.src='https://placehold.co/80?text=Live'" alt="">
                                                <div>
                                                    <div class="font-semibold text-slate-800"><?php echo htmlspecialchars($ch['name']); ?></div>
                                                    <div class="text-[10px] text-slate-400 max-w-xs truncate"><?php echo htmlspecialchars($ch['stream_url']); ?></div>
                                                </div>
                                            </td>
                                            <td class="py-3 text-xs font-semibold">
                                                <span class="px-2 py-0.5 rounded-full <?php echo $ch['stream_type'] == 'DASH_DRM' ? 'bg-orange-50 text-orange-600' : 'bg-red-50 text-red-600'; ?>">
                                                    <?php echo htmlspecialchars($ch['stream_type']); ?>
                                                </span>
                                            </td>
                                            <td class="py-3 text-xs text-slate-500">
                                                <?php echo htmlspecialchars($ch['category_name'] ?? $ch['category'] ?? 'General'); ?>
                                            </td>
                                            <td class="py-3 text-right">
                                                <form method="POST" action="" onsubmit="return confirm('Ensure deletion?');" class="inline">
                                                    <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                                                    <input type="hidden" name="action" value="delete_channel">
                                                    <input type="hidden" name="id" value="<?php echo $ch['id']; ?>">
                                                    <button type="submit" class="text-xs text-red-500 font-bold hover:underline">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    <?php end2: foreach ($channelsList as $ch): ?><?php endforeach; ?>
                                <?php endif; ?>
                            </tbody>
                        </table>
                    </div>
                </div>

                <!-- Movies List -->
                <div class="bg-white rounded-2xl border border-slate-100 shadow-sm p-6">
                    <h3 class="text-base font-bold text-slate-800 mb-4">Manage VOD Movies</h3>
                    <div class="overflow-x-auto">
                        <table class="w-full text-left text-sm text-slate-600">
                            <thead>
                                <tr class="border-b text-xs text-slate-400">
                                    <th class="pb-3 font-semibold">Movie</th>
                                    <th class="pb-3 font-semibold">Year</th>
                                    <th class="pb-3 font-semibold">Genre</th>
                                    <th class="pb-3 font-semibold text-right">Actions</th>
                                </tr>
                            </thead>
                            <tbody class="divide-y divide-slate-50">
                                <?php if (empty($moviesList)): ?>
                                    <tr>
                                        <td colspan="4" class="py-4 text-center text-slate-400 text-sm">No VOD movies in database.</td>
                                    </tr>
                                <?php else: ?>
                                    <?php foreach ($moviesList as $mv): ?>
                                        <tr>
                                            <td class="py-3 flex items-center space-x-3">
                                                <img class="h-8 w-6 rounded object-cover bg-slate-50 border" src="<?php echo htmlspecialchars($mv['poster_url']); ?>" onerror="this.src='https://placehold.co/60x80?text=VOD'" alt="">
                                                <div>
                                                    <div class="font-semibold text-slate-800"><?php echo htmlspecialchars($mv['name']); ?></div>
                                                    <div class="text-[10px] text-slate-400 max-w-xs truncate"><?php echo htmlspecialchars($mv['video_url']); ?></div>
                                                </div>
                                            </td>
                                            <td class="py-3 text-xs text-slate-500"><?php echo $mv['release_year']; ?></td>
                                            <td class="py-3 text-xs">
                                                <span class="px-2 py-0.5 rounded-full bg-blue-50 text-blue-600 font-semibold">
                                                    <?php echo htmlspecialchars($mv['category_name'] ?? $mv['category'] ?? 'Movies'); ?>
                                                </span>
                                            </td>
                                            <td class="py-3 text-right">
                                                <form method="POST" action="" onsubmit="return confirm('Confirm deleting movie?');" class="inline">
                                                    <input type="hidden" name="csrf_token" value="<?php echo htmlspecialchars($csrf_token); ?>">
                                                    <input type="hidden" name="action" value="delete_movie">
                                                    <input type="hidden" name="id" value="<?php echo $mv['id']; ?>">
                                                    <button type="submit" class="text-xs text-red-500 font-bold hover:underline">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    <?php end3: foreach ($moviesList as $mv): ?><?php endforeach; ?>
                                <?php endif; ?>
                            </tbody>
                        </table>
                    </div>
                </div>

                <!-- Logs and Events Table -->
                <div class="bg-white rounded-2xl border border-slate-100 shadow-sm p-6">
                    <h3 class="text-sm font-bold text-slate-800 mb-4 flex items-center">
                        <span class="h-2 w-2 rounded-full bg-orange-500 mr-2 anim-pulse"></span>
                        Recent Admin Access & Activity Logs
                    </h3>
                    <div class="text-xs text-slate-500 overflow-y-auto max-h-60 border rounded-xl divide-y bg-slate-50/50">
                        <?php foreach($logsList as $log): ?>
                            <div class="p-3 flex justify-between items-center hover:bg-slate-50 transition">
                                <div class="space-y-0.5">
                                    <div class="text-slate-800 font-semibold"><?php echo htmlspecialchars($log['action']); ?></div>
                                    <div class="text-slate-400"><?php echo htmlspecialchars($log['details'] ?? ''); ?></div>
                                </div>
                                <div class="text-right text-[10px] text-slate-400 font-mono">
                                    <div>User: <?php echo htmlspecialchars($log['username']); ?> (IP: <?php echo htmlspecialchars($log['ip_address']); ?>)</div>
                                    <div><?php echo $log['created_at'] ?? ''; ?></div>
                                </div>
                            </div>
                        <?php end4: foreach($logsList as $log): ?><?php endforeach; ?>
                    </div>
                </div>
            </div>
        </div>
    </div>
</body>
</html>
