#!/usr/bin/env bash
# Chạy MỘT LẦN trên VPS Ubuntu 22.04/24.04 bằng root:  sudo bash setup-vps.sh
set -euo pipefail

apt-get update
apt-get install -y ca-certificates curl jq openssl ufw

# Docker Engine từ kho chính thức
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
# shellcheck disable=SC1091
codename="$(. /etc/os-release && echo "$VERSION_CODENAME")"
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $codename stable" \
  > /etc/apt/sources.list.d/docker.list
apt-get update
apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# Swap 4 GB phòng OOM
if ! swapon --show | grep -q .; then
  fallocate -l 4G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

# Elasticsearch yêu cầu vm.max_map_count
cat > /etc/sysctl.d/99-hospital.conf <<'CONF'
vm.max_map_count=262144
vm.swappiness=10
CONF
sysctl --system > /dev/null

# User triển khai (nhóm docker tương đương quyền root: chỉ dùng cho CD, chỉ đăng nhập bằng SSH key)
id deploy > /dev/null 2>&1 || useradd -m -s /bin/bash deploy
usermod -aG docker deploy
install -d -o deploy -g deploy -m 750 /opt/hospital

# Chỉ mở SSH và API Gateway. Các cổng quản trị đã bind 127.0.0.1 (Docker bỏ qua ufw với cổng publish).
ufw allow OpenSSH
ufw allow 8080/tcp
ufw --force enable

echo "Xong. Tiếp theo: thêm public key cho user deploy và tạo /opt/hospital/.env"
