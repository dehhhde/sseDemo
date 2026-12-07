# 🚀 GitHub 仓库设置指南

## 📋 前置准备

### 1. 确认已安装 Git

```bash
git --version
```

如果未安装，请访问：https://git-scm.com/download/win

### 2. 配置 Git 用户信息（首次使用）

```bash
git config --global user.name "Your Name"
git config --global user.email "your.email@example.com"
```

---

## 🎯 方法一：命令行方式（推荐）

### Step 1: 在 GitHub 创建新仓库

1. 访问 https://github.com/new
2. 填写仓库信息：
   - **Repository name**: `sse-agent-demo`
   - **Description**: 企业级 SSE 连接管理器 Demo - Agent Run 生命周期管理
   - **Public** 或 **Private**（根据需要选择）
   - ⚠️ **不要**勾选 "Initialize this repository with a README"
3. 点击 "Create repository"

### Step 2: 在本地初始化 Git 仓库

打开 PowerShell，进入项目目录：

```powershell
cd d:\code\sseDemo

# 初始化 Git 仓库
git init

# 添加所有文件
git add .

# 查看将要提交的文件
git status

# 创建初始提交
git commit -m "Initial commit: 企业级 SSE 连接管理器 Demo"
```

### Step 3: 连接到 GitHub 远程仓库

**替换 `YOUR_USERNAME` 为您的 GitHub 用户名：**

```powershell
# 添加远程仓库
git remote add origin https://github.com/YOUR_USERNAME/sse-agent-demo.git

# 推送到 GitHub（主分支）
git branch -M main
git push -u origin main
```

### Step 4: 验证上传成功

访问您的 GitHub 仓库页面，应该能看到所有文件。

---

## 🎯 方法二：GitHub Desktop（适合不熟悉命令行的用户）

### Step 1: 下载 GitHub Desktop

访问：https://desktop.github.com/

### Step 2: 安装并登录

1. 安装 GitHub Desktop
2. 登录您的 GitHub 账号

### Step 3: 添加本地仓库

1. 点击 **File** → **Add local repository**
2. 选择 `d:\code\sseDemo`
3. 如果提示 "This directory does not appear to be a Git repository"
   - 点击 "create a repository"
   - 填写名称和描述
   - 点击 "Create Repository"

### Step 4: 发布到 GitHub

1. 点击 **Publish repository**
2. 填写仓库信息
3. 选择 Public 或 Private
4. 点击 **Publish Repository**

---

## 📝 推荐的提交信息规范

```bash
# 格式
<type>(<scope>): <subject>

# 示例
feat(backend): 实现 SSE 连接管理器
fix(frontend): 修复事件解析错误
docs(readme): 更新快速启动指南
refactor(manager): 优化 Run 生命周期管理
test(service): 添加 Agent 服务单元测试
```

**Type 类型：**
- `feat`: 新功能
- `fix`: 修复 bug
- `docs`: 文档修改
- `refactor`: 重构
- `test`: 测试相关
- `chore`: 构建/工具相关

---

## 🌿 推荐的分支策略

### 基础分支

```bash
main          # 主分支（稳定版本）
develop       # 开发分支
feature/*     # 功能分支
bugfix/*      # 修复分支
```

### 创建开发分支

```bash
# 创建并切换到 develop 分支
git checkout -b develop

# 推送到远程
git push -u origin develop
```

### 创建功能分支

```bash
# 从 develop 创建功能分支
git checkout develop
git checkout -b feature/add-llm-integration

# 开发完成后合并回 develop
git checkout develop
git merge feature/add-llm-integration

# 推送到远程
git push origin develop
```

---

## 📦 .gitignore 文件说明

项目已包含 `.gitignore` 文件，以下内容会被忽略：

**后端：**
- `target/` - Maven 构建目录
- `*.class` - 编译的 Java 类
- `.idea/` - IntelliJ IDEA 配置
- `*.iml` - IDEA 模块文件

**前端：**
- `node_modules/` - npm 依赖
- `dist/` - 构建输出
- `*.local` - 本地配置

**其他：**
- `*.log` - 日志文件
- `.DS_Store` - macOS 文件
- `Thumbs.db` - Windows 文件

---

## 🏷️ 推荐的 Release 标签

```bash
# 创建标签
git tag -a v1.0.0 -m "Release v1.0.0: MVP 版本"

# 推送标签到远程
git push origin v1.0.0

# 推送所有标签
git push origin --tags
```

**版本号规范（Semantic Versioning）：**
- `v1.0.0` - 主版本.次版本.修订号
- `v1.0.0` - MVP 版本（Phase 1-2）
- `v2.0.0` - 生产就绪版本（Phase 3）
- `v3.0.0` - 完整企业级版本（Phase 4）

---

## 📄 GitHub README 徽章

在 README.md 顶部添加徽章：

```markdown
# SSE Agent Demo

![Java](https://img.shields.io/badge/Java-17+-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green)
![Vue](https://img.shields.io/badge/Vue-3-blue)
![License](https://img.shields.io/badge/license-MIT-blue)
![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen)
```

---

## 🔒 安全提醒

### ⚠️ 不要提交的内容

```bash
# 敏感信息
*.key
*.pem
*.env
secrets.yml
credentials.json

# API 密钥
*_api_key*
*_secret*
```

### 检查是否有敏感信息

```bash
# 在提交前搜索可能的敏感信息
git diff --cached | grep -i "password\|secret\|key\|token"
```

---

## 🌐 GitHub Pages 部署（可选）

### 部署前端文档站点

```bash
# 1. 构建前端
cd frontend
npm run build

# 2. 创建 gh-pages 分支
git checkout --orphan gh-pages

# 3. 复制构建文件
cp -r frontend/dist/* .

# 4. 提交并推送
git add .
git commit -m "Deploy to GitHub Pages"
git push origin gh-pages

# 5. 在 GitHub Settings → Pages 中启用
```

---

## 📊 GitHub Actions CI/CD（可选）

创建 `.github/workflows/ci.yml`：

```yaml
name: CI

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main, develop ]

jobs:
  backend:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 17
      uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'
    - name: Build with Maven
      run: cd backend && mvn clean package -DskipTests

  frontend:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Set up Node.js
      uses: actions/setup-node@v3
      with:
        node-version: '18'
    - name: Install dependencies
      run: cd frontend && npm install
    - name: Build
      run: cd frontend && npm run build
```

---

## 🎯 完整操作脚本

创建一个一键上传脚本 `upload-to-github.ps1`：

```powershell
# upload-to-github.ps1
param(
    [Parameter(Mandatory=$true)]
    [string]$username,
    
    [Parameter(Mandatory=$false)]
    [string]$repoName = "sse-agent-demo"
)

Write-Host "开始上传到 GitHub..." -ForegroundColor Green

# 检查 Git 是否安装
if (!(Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host "错误: Git 未安装" -ForegroundColor Red
    exit 1
}

# 进入项目目录
Set-Location "d:\code\sseDemo"

# 初始化 Git 仓库
Write-Host "1. 初始化 Git 仓库..." -ForegroundColor Yellow
git init

# 添加所有文件
Write-Host "2. 添加文件..." -ForegroundColor Yellow
git add .

# 创建初始提交
Write-Host "3. 创建初始提交..." -ForegroundColor Yellow
git commit -m "Initial commit: 企业级 SSE 连接管理器 Demo"

# 添加远程仓库
Write-Host "4. 添加远程仓库..." -ForegroundColor Yellow
$remoteUrl = "https://github.com/$username/$repoName.git"
git remote add origin $remoteUrl

# 重命名分支为 main
Write-Host "5. 设置主分支..." -ForegroundColor Yellow
git branch -M main

# 推送到 GitHub
Write-Host "6. 推送到 GitHub..." -ForegroundColor Yellow
git push -u origin main

Write-Host ""
Write-Host "✅ 上传完成！" -ForegroundColor Green
Write-Host "仓库地址: https://github.com/$username/$repoName" -ForegroundColor Cyan
```

**使用方式：**

```powershell
# 替换 YOUR_USERNAME 为您的 GitHub 用户名
.\upload-to-github.ps1 -username "YOUR_USERNAME"
```

---

## 🔧 常见问题

### Q1: 推送时提示 "failed to push some refs"

**原因：** 远程仓库有本地没有的提交

**解决：**
```bash
# 拉取远程更改
git pull origin main --rebase

# 再次推送
git push origin main
```

### Q2: 推送时需要输入用户名密码

**原因：** GitHub 已不支持密码认证

**解决：** 使用 Personal Access Token

1. 访问：https://github.com/settings/tokens
2. 点击 "Generate new token (classic)"
3. 勾选 `repo` 权限
4. 生成并保存 token
5. 推送时使用 token 作为密码

### Q3: 文件太大无法推送

**原因：** GitHub 单文件限制 100MB

**解决：**
```bash
# 使用 Git LFS（大文件存储）
git lfs install
git lfs track "*.jar"
git lfs track "*.zip"
git add .gitattributes
git commit -m "Add Git LFS"
```

### Q4: 想要更改远程仓库地址

```bash
# 查看当前远程地址
git remote -v

# 修改远程地址
git remote set-url origin NEW_URL

# 验证
git remote -v
```

---

## 📚 相关文档

- [Git 官方文档](https://git-scm.com/doc)
- [GitHub 官方指南](https://guides.github.com/)
- [Git 中文教程](https://www.liaoxuefeng.com/wiki/896043488029600)

---

## ✅ 检查清单

上传前请确认：

- [ ] 已检查 `.gitignore` 文件
- [ ] 已移除敏感信息（API Key、密码等）
- [ ] 已更新 README.md
- [ ] 已测试代码可以正常运行
- [ ] 已编写清晰的 commit message
- [ ] 已添加适当的 LICENSE 文件

---

**文档版本**: 1.0  
**更新时间**: 2024-01  
**下一步**: 选择方法一或方法二开始上传！ 🚀
