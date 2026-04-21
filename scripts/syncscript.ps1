param(
    [Parameter(Position = 0)]
    [ValidateSet("up", "down", "logs", "status", "rebuild", "reset-db", "help")]
    [string]$Action = "up",

    [Parameter(Position = 1)]
    [ValidateSet("all", "backend", "frontend", "postgres", "redis")]
    [string]$Service = "all"
)

$ErrorActionPreference = "Stop"

$scriptRoot = Split-Path -Parent $PSScriptRoot
Set-Location $scriptRoot

function Invoke-Compose {
    param([string[]]$Args)
    docker compose @Args
}

function Show-Usage {
    Write-Host "SyncScript helper commands:" -ForegroundColor Cyan
    Write-Host "  .\scripts\syncscript.ps1 up"
    Write-Host "  .\scripts\syncscript.ps1 down"
    Write-Host "  .\scripts\syncscript.ps1 logs"
    Write-Host "  .\scripts\syncscript.ps1 status"
    Write-Host "  .\scripts\syncscript.ps1 rebuild backend"
    Write-Host "  .\scripts\syncscript.ps1 reset-db"
}

switch ($Action) {
    "up" {
        Write-Host "Starting SyncScript stack..." -ForegroundColor Green
        Invoke-Compose -Args @("up", "-d", "--build")
        Write-Host "Frontend: http://localhost:5173" -ForegroundColor Yellow
        Write-Host "Backend:  http://localhost:8080" -ForegroundColor Yellow
    }

    "down" {
        Write-Host "Stopping SyncScript stack..." -ForegroundColor Green
        Invoke-Compose -Args @("down")
    }

    "logs" {
        if ($Service -eq "all") {
            Invoke-Compose -Args @("logs", "-f")
        } else {
            Invoke-Compose -Args @("logs", "-f", $Service)
        }
    }

    "status" {
        Invoke-Compose -Args @("ps")
    }

    "rebuild" {
        if ($Service -eq "all") {
            Write-Host "Rebuilding all services..." -ForegroundColor Green
            Invoke-Compose -Args @("build")
            Invoke-Compose -Args @("up", "-d")
        } else {
            Write-Host "Rebuilding $Service..." -ForegroundColor Green
            Invoke-Compose -Args @("build", $Service)
            Invoke-Compose -Args @("up", "-d", $Service)
        }
    }

    "reset-db" {
        Write-Host "Resetting database volume (this deletes local DB data)..." -ForegroundColor Red
        Invoke-Compose -Args @("down", "-v")
        Invoke-Compose -Args @("up", "-d", "--build")
    }

    default {
        Show-Usage
    }
}
