import argparse
import base64
import getpass
import hashlib
import os
import re
import sys

parser = argparse.ArgumentParser()
parser.add_argument("login")
parser.add_argument("role", choices=["USER", "ADMIN"])
args = parser.parse_args()
if not re.fullmatch(r"[a-zA-Z0-9_.-]{1,64}", args.login):
    parser.error("Use 1–64 letters, numbers, dots, hyphens or underscores")
password = getpass.getpass() if sys.stdin.isatty() else sys.stdin.readline().rstrip("\n")
if len(password) < 8:
    parser.error("Minimum password length is 8")
salt = os.urandom(16)
digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 600000)
encoded = base64.b64encode(salt + digest).decode()
print("INSERT INTO app_user(login, role, password_hash) "
      f"VALUES ('{args.login}', '{args.role}', '{encoded}');")
