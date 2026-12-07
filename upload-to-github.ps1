# ========================================
# GitHub 上传脚本
# ========================================

param(
    [Parameter(Mandatory=$false)]
    [string]$username = "",
    
    [Parameter(Mandatory=$false)]
    [string]$repoName = "sse-agent-demo",
    
    [Parameter(Mandatory=$false)]
    [string]$commitMessage = "Initial commit: 企业级 SSE 连接管理器 Demo"
)

# 颜色输出函数
function Write-ColorOutput {
    param(
        [string]$Message,
        [string]$Color = "White"
    )
    Write-Host $Message -ForegroundColor $Color
}

# 显示横幅
function Show-Banner {
    Write-ColorOutput ""
    Write-ColorOutput "╔════════════════════════════════════════════════════════════╗" Cyan
    Write-ColorOutput "║                                                            ║" Cyan
    Write-ColorOutput "║          GitHub 仓库上传工具                                ║" Cyan
    Write-ColorOutput "║          SSE Agent Demo                                    ║" Cyan
    Write-ColorOutput "║                                                            ║" Cyan
    Write-ColorOutput "╚════════════════════════════════════════════════════════════╝" Cyan
    Write-ColorOutput ""
}

# 检查 Git 是否安装
function Test-GitInstalled {
    if (!(Get-Command git -ErrorAction SilentlyContinue)) {
        Write-ColorOutput "❌ 错误: Git 未安装" Red
        Write-ColorOutput ""
        Write-ColorOutput "请访问 https://git-scm.com/download/win 下载安装" Yellow
        return $false
    }
    Write-ColorOutput "✅ Git 已安装" Green
    return $true
}

# 检查 Git 配置
function Test-GitConfig {
    $userName = git config --global user.name
    $userEmail = git config --global user.email
    
    if ([string]::IsNullOrEmpty($userName) -or [string]::IsNullOrEmpty($userEmail)) {
        Write-ColorOutput "⚠️  Git 用户信息未配置" Yellow
        Write-ColorOutput ""
        Write-ColorOutput "请运行以下命令配置:" White
        Write-ColorOutput "  git config --global user.name `"Your Name`"" Gray
        Write-ColorOutput "  git config --global user.email `"your.email@example.com`"" Gray
        Write-ColorOutput ""
        
        $configure = Read-Host "是否现在配置? (y/n)"
        if ($configure -eq "y" -or $configure -eq "Y") {
            $name = Read-Host "请输入您的名字"
            $email = Read-Host "请输入您的邮箱"
            
            git config --global user.name "$name"
            git config --global user.email "$email"
            
            Write-ColorOutput "✅ Git 配置完成" Green
            return $true
        }
        return $false
    }
    
    Write-ColorOutput "✅ Git 配置正常" Green
    Write-ColorOutput "   用户: $userName" Gray
    Write-ColorOutput "   邮箱: $userEmail" Gray
    return $true
}

# 获取 GitHub 用户名
function Get-GitHubUsername {
    if ([string]::IsNullOrEmpty($script:username)) {
        Write-ColorOutput ""
        Write-ColorOutput "请输入您的 GitHub 用户名:" Yellow
        $script:username = Read-Host "GitHub 用户名"
        
        if ([string]::IsNullOrEmpty($script:username)) {
            Write-ColorOutput "❌ 用户名不能为空" Red
            return $false
        }
    }
    
    Write-ColorOutput "✅ GitHub 用户名: $script:username" Green
    return $true
}

# 确认仓库信息
function Confirm-RepoInfo {
    Write-ColorOutput ""
    Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
    Write-ColorOutput "仓库信息确认:" White
    Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
    Write-ColorOutput "  GitHub 用户名: $script:username" White
    Write-ColorOutput "  仓库名称: $script:repoName" White
    Write-ColorOutput "  仓库地址: https://github.com/$script:username/$script:repoName" Gray
    Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
    Write-ColorOutput ""
    
    Write-ColorOutput "⚠️  请确保您已在 GitHub 上创建了该仓库！" Yellow
    Write-ColorOutput "   访问: https://github.com/new" Gray
    Write-ColorOutput ""
    
    $confirm = Read-Host "信息正确吗? (y/n)"
    return ($confirm -eq "y" -or $confirm -eq "Y")
}

# 检查是否已经是 Git 仓库
function Test-GitRepo {
    if (Test-Path ".git") {
        Write-ColorOutput "⚠️  当前目录已经是 Git 仓库" Yellow
        $reinit = Read-Host "是否重新初始化? (y/n)"
        
        if ($reinit -eq "y" -or $reinit -eq "Y") {
            Remove-Item -Path ".git" -Recurse -Force
            Write-ColorOutput "✅ 已删除现有 Git 仓库" Green
            return $false
        }
        return $true
    }
    return $false
}

# 执行 Git 操作
function Invoke-GitUpload {
    try {
        # 步骤 1: 初始化或检查 Git 仓库
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 1/6: 初始化 Git 仓库" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        
        $isRepo = Test-GitRepo
        if (-not $isRepo) {
            git init
            Write-ColorOutput "✅ Git 仓库初始化完成" Green
        } else {
            Write-ColorOutput "✅ 使用现有 Git 仓库" Green
        }
        
        # 步骤 2: 添加文件
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 2/6: 添加文件" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        
        git add .
        
        $status = git status --short
        if ($status) {
            Write-ColorOutput "✅ 已添加以下文件:" Green
            $status | ForEach-Object { Write-ColorOutput "   $_" Gray }
        } else {
            Write-ColorOutput "⚠️  没有新文件需要添加" Yellow
        }
        
        # 步骤 3: 创建提交
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 3/6: 创建提交" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        
        git commit -m "$script:commitMessage"
        Write-ColorOutput "✅ 提交创建完成" Green
        Write-ColorOutput "   消息: $script:commitMessage" Gray
        
        # 步骤 4: 添加远程仓库
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 4/6: 配置远程仓库" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        
        $remoteUrl = "https://github.com/$script:username/$script:repoName.git"
        
        # 检查是否已存在 origin
        $existingRemote = git remote get-url origin 2>$null
        if ($existingRemote) {
            Write-ColorOutput "⚠️  远程仓库 origin 已存在: $existingRemote" Yellow
            $update = Read-Host "是否更新为新地址? (y/n)"
            
            if ($update -eq "y" -or $update -eq "Y") {
                git remote set-url origin $remoteUrl
                Write-ColorOutput "✅ 远程仓库地址已更新" Green
            }
        } else {
            git remote add origin $remoteUrl
            Write-ColorOutput "✅ 远程仓库已添加" Green
        }
        
        Write-ColorOutput "   地址: $remoteUrl" Gray
        
        # 步骤 5: 设置主分支
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 5/6: 设置主分支" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        
        git branch -M main
        Write-ColorOutput "✅ 主分支设置为 main" Green
        
        # 步骤 6: 推送到 GitHub
        Write-ColorOutput ""
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput "步骤 6/6: 推送到 GitHub" Yellow
        Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
        Write-ColorOutput ""
        Write-ColorOutput "⚠️  即将推送到远程仓库..." Yellow
        Write-ColorOutput "   如果提示输入密码，请使用 Personal Access Token" Gray
        Write-ColorOutput "   获取 Token: https://github.com/settings/tokens" Gray
        Write-ColorOutput ""
        
        $push = Read-Host "确认推送? (y/n)"
        if ($push -ne "y" -and $push -ne "Y") {
            Write-ColorOutput "❌ 用户取消推送" Red
            return $false
        }
        
        git push -u origin main
        
        Write-ColorOutput ""
        Write-ColorOutput "✅ 推送成功！" Green
        
        return $true
        
    } catch {
        Write-ColorOutput ""
        Write-ColorOutput "❌ 错误: $_" Red
        return $false
    }
}

# 显示成功信息
function Show-Success {
    Write-ColorOutput ""
    Write-ColorOutput "╔════════════════════════════════════════════════════════════╗" Green
    Write-ColorOutput "║                                                            ║" Green
    Write-ColorOutput "║   🎉 恭喜！项目已成功上传到 GitHub！                       ║" Green
    Write-ColorOutput "║                                                            ║" Green
    Write-ColorOutput "╚════════════════════════════════════════════════════════════╝" Green
    Write-ColorOutput ""
    Write-ColorOutput "📂 仓库地址:" White
    Write-ColorOutput "   https://github.com/$script:username/$script:repoName" Cyan
    Write-ColorOutput ""
    Write-ColorOutput "🎯 下一步操作:" White
    Write-ColorOutput "   1. 访问仓库页面查看文件" Gray
    Write-ColorOutput "   2. 编辑 README.md 添加项目说明" Gray
    Write-ColorOutput "   3. 在 Settings 中配置仓库设置" Gray
    Write-ColorOutput "   4. 添加 Topics 标签便于搜索" Gray
    Write-ColorOutput ""
    Write-ColorOutput "📚 有用的命令:" White
    Write-ColorOutput "   git status           查看状态" Gray
    Write-ColorOutput "   git log              查看提交历史" Gray
    Write-ColorOutput "   git remote -v        查看远程仓库" Gray
    Write-ColorOutput ""
}

# ========================================
# 主程序
# ========================================

Show-Banner

# 检查环境
Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan
Write-ColorOutput "环境检查" Yellow
Write-ColorOutput "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━" Cyan

if (-not (Test-GitInstalled)) {
    exit 1
}

if (-not (Test-GitConfig)) {
    exit 1
}

# 切换到项目目录
$projectDir = "d:\code\sseDemo"
if (-not (Test-Path $projectDir)) {
    Write-ColorOutput "❌ 错误: 项目目录不存在: $projectDir" Red
    exit 1
}

Set-Location $projectDir
Write-ColorOutput "✅ 项目目录: $projectDir" Green

# 获取用户信息
if (-not (Get-GitHubUsername)) {
    exit 1
}

# 确认信息
if (-not (Confirm-RepoInfo)) {
    Write-ColorOutput "❌ 操作已取消" Red
    exit 1
}

# 执行上传
if (Invoke-GitUpload) {
    Show-Success
} else {
    Write-ColorOutput ""
    Write-ColorOutput "❌ 上传失败，请检查错误信息" Red
    Write-ColorOutput ""
    Write-ColorOutput "常见问题:" Yellow
    Write-ColorOutput "  1. 确保已在 GitHub 上创建仓库" Gray
    Write-ColorOutput "  2. 检查网络连接" Gray
    Write-ColorOutput "  3. 确认 GitHub 用户名正确" Gray
    Write-ColorOutput "  4. 使用 Personal Access Token 而非密码" Gray
    Write-ColorOutput ""
    Write-ColorOutput "详细文档: GITHUB_SETUP.md" Cyan
}
