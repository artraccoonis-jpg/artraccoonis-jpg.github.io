#!/data/data/com.termux/files/usr/bin/bash
# Студия ArtRaccoon · настройка планшета в Termux (без паролей и ключей-секретов).
# Что делает: ставит openssh и python, добавляет ОТКРЫТЫЙ ключ компьютера студии, включает sshd
# (порт 8022) и автозапуск через Termux:Boot, печатает данные для подключения.
# Безопасно запускать повторно.
set -u
H="${HOME:-/data/data/com.termux/files/home}"
P="${PREFIX:-/data/data/com.termux/files/usr}"
DRY="${TABLET_DRYRUN:-0}"
KEY='ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIHPIMPfa9Mu+jJ0FX8HTfyhsH1e7g2WD8fo1NlouQ397 aelita-box'
say(){ printf '\n\033[1;35m▶ %s\033[0m\n' "$*"; }
ok(){ printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
bad(){ printf '\033[1;31m✖ %s\033[0m\n' "$*"; }

say "1/5 Пакеты (2–5 минут, не закрывай Termux)"
if [ "$DRY" != 1 ]; then
  export DEBIAN_FRONTEND=noninteractive
  APT="apt-get -y -o Dpkg::Options::=--force-confnew -o Dpkg::Options::=--force-confold"
  $APT update >/dev/null 2>&1 || bad "apt update не прошёл (проверь Wi‑Fi), пробую дальше"
  $APT upgrade >/dev/null 2>&1 || true
  $APT install openssh python curl procps >/dev/null 2>&1 && ok "openssh, python, curl, procps" || bad "установка пакетов не удалась — повтори команду"
fi

say "2/5 Ключ компьютера студии"
mkdir -p "$H/.ssh" && chmod 700 "$H/.ssh"
touch "$H/.ssh/authorized_keys" && chmod 600 "$H/.ssh/authorized_keys"
grep -qF "${KEY%% aelita-box}" "$H/.ssh/authorized_keys" || echo "$KEY" >> "$H/.ssh/authorized_keys"
ok "открытый ключ добавлен (входить можно только по ключу)"

say "3/5 Настройка sshd (порт 8022, без паролей)"
if [ "$DRY" != 1 ]; then
  ssh-keygen -A >/dev/null 2>&1
  CFG="$P/etc/ssh/sshd_config"
  touch "$CFG"
  for kv in "PasswordAuthentication no" "PubkeyAuthentication yes" "Port 8022"; do
    k=${kv%% *}; grep -q "^$k " "$CFG" && sed -i "s/^$k .*/$kv/" "$CFG" || echo "$kv" >> "$CFG"
  done
  pgrep -x sshd >/dev/null || sshd
  sleep 1
  pgrep -x sshd >/dev/null && ok "sshd запущен" || bad "sshd не запустился"
fi

say "4/5 Автозапуск через Termux:Boot"
mkdir -p "$H/.termux/boot"
cat > "$H/.termux/boot/10-sshd.sh" <<'B'
#!/data/data/com.termux/files/usr/bin/sh
termux-wake-lock
while true; do pgrep -x sshd >/dev/null || sshd; sleep 120; done
B
chmod 755 "$H/.termux/boot/10-sshd.sh"
ok "скрипт автозапуска создан (приложение Termux:Boot надо один раз открыть)"
[ "$DRY" != 1 ] && command -v termux-wake-lock >/dev/null && termux-wake-lock

say "5/5 Данные для студии"
U=$(id -un 2>/dev/null)
W=$(ip -4 addr 2>/dev/null | awk '/inet 192\.168|inet 10\.|inet 172\.(1[6-9]|2[0-9]|3[01])\./{print $2}' | head -1)
T=$(ip -4 addr 2>/dev/null | awk '/inet 100\./{print $2}' | head -1)
FP=$(ssh-keygen -lf "$P/etc/ssh/ssh_host_ed25519_key.pub" 2>/dev/null | awk '{print $2}')
getp(){ getprop "$1" 2>/dev/null; }
{
  echo "=== ПЛАНШЕТ · ДАННЫЕ ДЛЯ СТУДИИ ==="
  echo "Модель:   $(getp ro.product.model) · Android $(getp ro.build.version.release) · $(uname -m)"
  echo "Termux:   пользователь $U · sshd порт 8022 · $(pgrep -x sshd >/dev/null && echo работает || echo НЕ работает)"
  echo "Wi‑Fi IP: ${W:-не найден}"
  echo "Tailscale: ${T:-пока не виден (включи Tailscale и повтори команду)}"
  echo "Ключ sshd: ${FP:-нет}"
  echo "Автозапуск: $([ -x "$H/.termux/boot/10-sshd.sh" ] && echo готов)"
  echo "================================="
} | tee "$H/tablet-info.txt"
printf '\n\033[1;36mСфоткай или скопируй блок выше и пришли в чат.\033[0m\n'
