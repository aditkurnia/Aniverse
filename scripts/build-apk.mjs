import { copyFileSync, existsSync, mkdirSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const androidDir = join(root, "android");

const sourceData = join(root, "src", "data", "official-youtube.json");
const targetData = join(androidDir, "app", "src", "main", "assets", "official-youtube.json");
if (existsSync(sourceData)) {
  mkdirSync(dirname(targetData), { recursive: true });
  copyFileSync(sourceData, targetData);
  console.log("✓ official-youtube.json disalin ke assets Android");
}

function findJava() {
  const candidates = [
    process.env.JAVA_HOME && join(process.env.JAVA_HOME, "bin", process.platform === "win32" ? "java.exe" : "java"),
    "C:/Program Files/Android/Android Studio/jbr/bin/java.exe",
    "C:/Program Files/Android/Android Studio/jre/bin/java.exe",
  ].filter(Boolean);
  for (const candidate of candidates) {
    if (existsSync(candidate)) return candidate;
  }
  return "java";
}

const java = findJava();
const wrapperJar = join(androidDir, "gradle", "wrapper", "gradle-wrapper.jar");
const result = spawnSync(
  java,
  ["-cp", wrapperJar, "org.gradle.wrapper.GradleWrapperMain", "assembleDebug"],
  { cwd: androidDir, stdio: "inherit" },
);
process.exit(result.status ?? 1);
