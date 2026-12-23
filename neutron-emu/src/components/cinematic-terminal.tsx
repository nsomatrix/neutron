"use client";

import React, { useState, useEffect, useRef, useCallback, useSyncExternalStore } from "react";
import { motion, AnimatePresence } from "framer-motion";
import Image from "next/image";
import Link from "next/link";
import logoImg from "@/assets/ntn.png";
import { useTheme } from "next-themes";
import {
  Terminal as TerminalIcon,
  Cpu,
  X,
  Minimize2,
  Square,
  Info,
  Gamepad2,
  Folder,
  FileArchive,
  Check,
} from "lucide-react";

const gameVideos: Record<string, { mp4: string; webm: string }> = {
  ninja_offline: { mp4: "/demos/ninja-offline.mp4", webm: "/demos/ninja-offline.webm" },
  bounce_tales: { mp4: "/demos/bounce-tales.mp4", webm: "/demos/bounce-tales.webm" },
  gokart: { mp4: "/demos/gokart.mp4", webm: "/demos/gokart.webm" },
  rollercoaster: { mp4: "/demos/rollercoaster-rush.mp4", webm: "/demos/rollercoaster-rush.webm" },
};

const gameNames: Record<string, string> = {
  ninja_offline: "Ninja School Offline",
  bounce_tales: "Bounce Tales",
  gokart: "3D Go-Kart Racing",
  rollercoaster: "Rollercoaster Rush",
};

const gameDurations: Record<string, number> = {
  ninja_offline: 4600,
  bounce_tales: 15800,
  gokart: 4300,
  rollercoaster: 6800,
};

const ambientGlows: Record<string, string> = {
  terminal: "from-cyan-500/25 via-blue-500/20 to-indigo-500/25",
  ninja_offline: "from-cyan-400/30 via-blue-500/25 to-indigo-500/25",
  bounce_tales: "from-emerald-400/30 via-teal-500/25 to-lime-400/20",
  gokart: "from-amber-400/30 via-orange-500/25 to-rose-500/25",
  rollercoaster: "from-violet-500/30 via-fuchsia-500/25 to-purple-500/25",
};

const jarFiles = [
  { id: "ninja_offline", filename: "ninja_school_offline.jar", size: "354 KB" },
  { id: "bounce_tales", filename: "bounce_tales.jar", size: "612 KB" },
  { id: "gokart", filename: "gokart_3d.jar", size: "446 KB" },
  { id: "rollercoaster", filename: "rollercoaster_rush.jar", size: "389 KB" },
] as const;

const keypadDigits = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"] as const;

const dpadButtons = [
  { id: "UP_LEFT", label: "↖", title: "Up-Left" },
  { id: "UP", label: "▲", title: "Up" },
  { id: "UP_RIGHT", label: "↗", title: "Up-Right" },
  { id: "LEFT", label: "◀", title: "Left" },
  { id: "OK", label: "OK", title: "SELECT / FIRE" },
  { id: "RIGHT", label: "▶", title: "Right" },
  { id: "DOWN_LEFT", label: "↙", title: "Down-Left" },
  { id: "DOWN", label: "▼", title: "Down" },
  { id: "DOWN_RIGHT", label: "↘", title: "Down-Right" },
] as const;

type AppState = "typing" | "booting" | "launcher" | "gameplay";
type GraphicsFilter = "nearest" | "scanlines" | "lcd";
type EmulatorTheme = "dark" | "light" | "dracula";

interface ThemePalette {
  windowBg: string;
  titleBarBg: string;
  menuBarBg: string;
  textColor: string;
  borderColor: string;
  dropdownBg: string;
  dropdownHover: string;
  keypadPanelBg: string;
  keypadBtnBg: string;
  keypadBtnHover: string;
  keypadBtnPressed: string;
  keypadBorder: string;
}

const themeStyles: Record<EmulatorTheme, ThemePalette> = {
  dracula: {
    windowBg: "bg-[#282a36]",
    titleBarBg: "bg-[#1e1f29]",
    menuBarBg: "bg-[#21222c]",
    textColor: "text-[#f8f8f2]",
    borderColor: "border-[#44475a]",
    dropdownBg: "bg-[#282a36]",
    dropdownHover: "hover:bg-[#44475a]",
    keypadPanelBg: "bg-[#21222c]",
    keypadBtnBg: "bg-[#343746] text-[#f8f8f2]",
    keypadBtnHover: "hover:bg-[#3f4354]",
    keypadBtnPressed: "bg-[#6272a4] text-white border-[#bd93f9]",
    keypadBorder: "border-[#44475a]",
  },
  dark: {
    windowBg: "bg-[#1e1e1e]",
    titleBarBg: "bg-[#121212]",
    menuBarBg: "bg-[#1a1a1a]",
    textColor: "text-[#fafafa]",
    borderColor: "border-[#2d2d2d]",
    dropdownBg: "bg-[#1e1e1e]",
    dropdownHover: "hover:bg-[#2d2d2d]",
    keypadPanelBg: "bg-[#1b1b1b]",
    keypadBtnBg: "bg-[#2b2b2b] text-[#e5e5e5]",
    keypadBtnHover: "hover:bg-[#353535]",
    keypadBtnPressed: "bg-blue-600/80 text-white border-blue-400",
    keypadBorder: "border-[#3a3a3a]",
  },
  light: {
    windowBg: "bg-[#ffffff]",
    titleBarBg: "bg-[#f3f4f6]",
    menuBarBg: "bg-[#e5e7eb]",
    textColor: "text-[#09090b]",
    borderColor: "border-[#d1d5db]",
    dropdownBg: "bg-[#ffffff]",
    dropdownHover: "hover:bg-[#f3f4f6]",
    keypadPanelBg: "bg-[#f2f2f2]",
    keypadBtnBg: "bg-[#ffffff] text-[#1e1e1e]",
    keypadBtnHover: "hover:bg-[#e8eaed]",
    keypadBtnPressed: "bg-blue-600 text-white border-blue-700",
    keypadBorder: "border-slate-300",
  },
};

interface VirtualKeypadPanelProps {
  theme: ThemePalette;
  activeKey: string | null;
  onPressKey: (keyId: string, label: string) => void;
  onClose: () => void;
}

function VirtualKeypadPanel({
  theme,
  activeKey,
  onPressKey,
  onClose,
}: VirtualKeypadPanelProps) {
  const keyClass = (keyId: string) =>
    `flex items-center justify-center rounded-[5px] border text-[10px] font-bold font-sans leading-none select-none cursor-pointer transition-[transform,background-color,border-color,color] duration-150 ease-out ${
      activeKey === keyId
        ? `${theme.keypadBtnPressed} translate-y-[1px] scale-[0.96] shadow-inner`
        : `${theme.keypadBtnBg} ${theme.keypadBorder} ${theme.keypadBtnHover} shadow-[0_1px_0_rgba(0,0,0,0.18)]`
    }`;

  return (
    <div
      className={`h-[136px] px-2 py-1.5 flex flex-col gap-1.5 border-t ${theme.borderColor} ${theme.keypadPanelBg}`}
      aria-label="Virtual Keypad"
    >
      {/* Top Bar: Menu (SOFT1), Close, Back (SOFT2) */}
      <div className="grid grid-cols-3 gap-1.5 h-[24px] shrink-0">
        <button
          type="button"
          onClick={() => onPressKey("SOFT1", "Menu (SOFT1)")}
          className={keyClass("SOFT1")}
        >
          Menu
        </button>
        <button
          type="button"
          onClick={onClose}
          className={keyClass("CLOSE")}
          title="Close virtual buttons"
        >
          Close
        </button>
        <button
          type="button"
          onClick={() => onPressKey("SOFT2", "Back (SOFT2)")}
          className={keyClass("SOFT2")}
        >
          Back
        </button>
      </div>

      {/* Main Split: 3x4 Numeric Keypad (Left) + 3x3 8-Way D-Pad (Right) */}
      <div className="grid grid-cols-2 gap-2 flex-1 min-h-0">
        <div className="grid grid-cols-3 grid-rows-4 gap-[3px]">
          {keypadDigits.map((digit) => {
            const keyId = `KEY_${digit}`;
            return (
              <button
                key={keyId}
                type="button"
                onClick={() => onPressKey(keyId, digit)}
                className={keyClass(keyId)}
              >
                {digit}
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-3 grid-rows-3 gap-[3px]">
          {dpadButtons.map((btn) => (
            <button
              key={btn.id}
              type="button"
              title={btn.title}
              onClick={() => onPressKey(btn.id, btn.title)}
              className={`${keyClass(btn.id)} ${btn.id === "OK" ? "text-[9px] tracking-tight" : "text-[10px]"}`}
            >
              {btn.label}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

export function CinematicTerminal() {
  const { resolvedTheme } = useTheme();
  const mounted = useSyncExternalStore(
    () => () => {},
    () => true,
    () => false
  );

  const isLight = mounted && resolvedTheme === "light";
  const [appState, setAppState] = useState<AppState>("typing");
  const [terminalText, setTerminalText] = useState("");
  const [bootLogs, setBootLogs] = useState<string[]>([]);
  const [selectedAppId, setSelectedAppId] = useState("ninja_offline");

  const [graphicsFilter, setGraphicsFilter] = useState<GraphicsFilter>("nearest");
  const [uiThemeState, setUiThemeState] = useState<EmulatorTheme | null>(null);
  const defaultTheme: EmulatorTheme = isLight ? "light" : "dracula";
  const uiTheme: EmulatorTheme = uiThemeState ?? defaultTheme;
  const activeTheme = themeStyles[uiTheme];

  const [activeMenu, setActiveMenu] = useState<string | null>(null);
  const [isAboutOpen, setIsAboutOpen] = useState(false);
  const [isSystemInfoOpen, setIsSystemInfoOpen] = useState(false);
  const [isFileChooserOpen, setIsFileChooserOpen] = useState(false);

  const [showVirtualKeypad, setShowVirtualKeypad] = useState(false);
  const [activeVirtualKey, setActiveVirtualKey] = useState<string | null>(null);
  const [keypadOsdLabel, setKeypadOsdLabel] = useState<string | null>(null);
  const [gameBanner, setGameBanner] = useState<string | null>(null);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);
  const [autoKeypadEnabled, setAutoKeypadEnabled] = useState(true);

  const logTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const noticeTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const osdTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const bannerTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const pressTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const menuRef = useRef<HTMLDivElement | null>(null);

  const flashStatusNotice = useCallback((msg: string, duration = 1600) => {
    if (noticeTimerRef.current) clearTimeout(noticeTimerRef.current);
    setStatusNotice(msg);
    noticeTimerRef.current = setTimeout(() => {
      setStatusNotice(null);
    }, duration);
  }, []);

  const flashOsd = useCallback((label: string, duration = 1300) => {
    if (osdTimerRef.current) clearTimeout(osdTimerRef.current);
    setKeypadOsdLabel(label);
    osdTimerRef.current = setTimeout(() => {
      setKeypadOsdLabel(null);
    }, duration);
  }, []);

  const flashGameBanner = useCallback((title: string, duration = 1800) => {
    if (bannerTimerRef.current) clearTimeout(bannerTimerRef.current);
    setGameBanner(title);
    bannerTimerRef.current = setTimeout(() => {
      setGameBanner(null);
    }, duration);
  }, []);

  const toggleVirtualKeypad = useCallback(
    (nextVisible: boolean, isManual = false) => {
      if (isManual) {
        setAutoKeypadEnabled(false);
        setActiveVirtualKey(null);
      }
      setShowVirtualKeypad(nextVisible);
      flashStatusNotice(
        nextVisible ? "Virtual Buttons: Enabled" : "Virtual Buttons: Disabled"
      );
      flashOsd(nextVisible ? "Virtual Buttons · Ctrl+B" : "Virtual Buttons · Closed");
    },
    [flashOsd, flashStatusNotice]
  );

  const handleManualVirtualKeyPress = useCallback(
    (keyId: string, label: string) => {
      setAutoKeypadEnabled(false);
      if (pressTimerRef.current) clearTimeout(pressTimerRef.current);
      setActiveVirtualKey(keyId);
      flashStatusNotice(`Virtual Key: ${label}`, 900);
      pressTimerRef.current = setTimeout(() => {
        setActiveVirtualKey(null);
      }, 180);
    },
    [flashStatusNotice]
  );

  const replayIntro = useCallback(() => {
    if (logTimerRef.current) clearTimeout(logTimerRef.current);
    if (noticeTimerRef.current) clearTimeout(noticeTimerRef.current);
    if (osdTimerRef.current) clearTimeout(osdTimerRef.current);
    if (bannerTimerRef.current) clearTimeout(bannerTimerRef.current);
    if (pressTimerRef.current) clearTimeout(pressTimerRef.current);
    setActiveMenu(null);
    setIsAboutOpen(false);
    setIsSystemInfoOpen(false);
    setIsFileChooserOpen(false);
    setActiveVirtualKey(null);
    setKeypadOsdLabel(null);
    setGameBanner(null);
    setStatusNotice(null);
    setAutoKeypadEnabled(true);

    const startTerminal = () => {
      setTerminalText("");
      setBootLogs([]);
      setAutoKeypadEnabled(true);
      setAppState("typing");
    };

    if (showVirtualKeypad) {
      setAutoKeypadEnabled(false);
      setShowVirtualKeypad(false);
      logTimerRef.current = setTimeout(startTerminal, 210);
    } else {
      startTerminal();
    }
  }, [showVirtualKeypad]);

  // Close JMenuBar dropdowns when clicking outside
  useEffect(() => {
    if (!activeMenu) return;
    const handleClickOutside = (event: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setActiveMenu(null);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, [activeMenu]);

  // Phase 1: Snappy terminal typing (~0.7s)
  useEffect(() => {
    if (appState !== "typing") return;

    const command = "java -jar neutron.jar";
    let index = 0;
    let bootDelayTimer: ReturnType<typeof setTimeout> | null = null;

    const interval = setInterval(() => {
      if (index < command.length) {
        const char = command.charAt(index);
        setTerminalText((prev) => prev + char);
        index++;
      } else {
        clearInterval(interval);
        bootDelayTimer = setTimeout(() => {
          setAppState("booting");
        }, 260);
      }
    }, 32);

    return () => {
      clearInterval(interval);
      if (bootDelayTimer) clearTimeout(bootDelayTimer);
    };
  }, [appState]);

  // Phase 2: Concise, high-signal boot sequence (~1.0s) -> straight into gameplay
  useEffect(() => {
    if (appState !== "booting") return;

    const logs = [
      "Neutron Core v1.5.0 · Java 17 LTS",
      "Display: 320×240 @ 60 FPS · JSR-135 Audio",
      "Mounted 4 verified MIDlet suites",
      "Launching Neutron Emulator",
    ];

    let logIndex = 0;

    const addLog = () => {
      if (logIndex < logs.length) {
        const line = logs[logIndex];
        logIndex++;
        if (line) {
          setBootLogs((prev) => [...prev, line]);
        }
        logTimerRef.current = setTimeout(addLog, 190);
      } else {
        logTimerRef.current = setTimeout(() => {
          setAppState("gameplay");
        }, 380);
      }
    };

    addLog();

    return () => {
      if (logTimerRef.current) clearTimeout(logTimerRef.current);
    };
  }, [appState]);

  // Attract Mode: cycle through showcase videos cleanly
  useEffect(() => {
    if (appState !== "gameplay") return;

    const gameSequence = ["ninja_offline", "bounce_tales", "gokart", "rollercoaster"];
    const currentDuration = gameDurations[selectedAppId] || 6000;

    const timer = setTimeout(() => {
      const currentIndex = gameSequence.indexOf(selectedAppId);
      const nextIndex = (currentIndex + 1) % gameSequence.length;
      const nextId = gameSequence[nextIndex];
      setSelectedAppId(nextId);
      flashGameBanner(gameNames[nextId] || "Neutron MIDlet");
    }, currentDuration);

    return () => clearTimeout(timer);
  }, [appState, selectedAppId, flashGameBanner]);

  // Virtual Buttons demonstration cycle during gameplay
  useEffect(() => {
    if (appState !== "gameplay" || !autoKeypadEnabled) return;

    const timers: ReturnType<typeof setTimeout>[] = [];
    const schedule = (fn: () => void, ms: number) => {
      const t = setTimeout(fn, ms);
      timers.push(t);
    };

    const runCycle = () => {
      schedule(() => {
        setShowVirtualKeypad(true);
        flashStatusNotice("Virtual Buttons: Enabled (Ctrl+B)", 2000);
        flashOsd("Virtual Buttons · Ctrl+B", 1800);
      }, 0);

      const pressSequence: Array<{ offset: number; key: string; holdMs: number }> = [
        { offset: 1100, key: "RIGHT", holdMs: 480 },
        { offset: 2250, key: "UP", holdMs: 480 },
        { offset: 3400, key: "OK", holdMs: 520 },
        { offset: 4600, key: "KEY_5", holdMs: 480 },
        { offset: 5800, key: "SOFT1", holdMs: 480 },
      ];

      pressSequence.forEach(({ offset, key, holdMs }) => {
        schedule(() => {
          setActiveVirtualKey(key);
        }, offset);
        schedule(() => {
          setActiveVirtualKey((prev) => (prev === key ? null : prev));
        }, offset + holdMs);
      });

      schedule(() => {
        setActiveVirtualKey("CLOSE");
      }, 7000);

      schedule(() => {
        setActiveVirtualKey(null);
      }, 7450);

      schedule(() => {
        setShowVirtualKeypad(false);
        flashStatusNotice("Virtual Buttons: Disabled", 1600);
      }, 7650);

      schedule(runCycle, 24000);
    };

    schedule(runCycle, 1800);

    return () => {
      timers.forEach(clearTimeout);
    };
  }, [appState, autoKeypadEnabled, flashOsd, flashStatusNotice]);

  // Clear all transient timers on unmount
  useEffect(() => {
    return () => {
      if (logTimerRef.current) clearTimeout(logTimerRef.current);
      if (noticeTimerRef.current) clearTimeout(noticeTimerRef.current);
      if (osdTimerRef.current) clearTimeout(osdTimerRef.current);
      if (bannerTimerRef.current) clearTimeout(bannerTimerRef.current);
      if (pressTimerRef.current) clearTimeout(pressTimerRef.current);
    };
  }, []);

  const isBooted = appState === "launcher" || appState === "gameplay";
  const activeGlowKey = !isBooted ? "terminal" : selectedAppId;

  return (
    <div className="w-full flex flex-col items-center">
      {/* Unified Showcase Stage: Terminal and Emulator share identical grid cell & base geometry */}
      <div className="relative w-full grid grid-cols-1 items-start">
        {/* Dynamic Ambient Glow synced to active game / terminal state */}
        {Object.entries(ambientGlows).map(([key, gradient]) => (
          <div
            key={key}
            aria-hidden="true"
            className={`absolute -inset-2.5 rounded-2xl bg-gradient-to-r ${gradient} blur-lg pointer-events-none transition-opacity duration-1000 ease-in-out ${
              activeGlowKey === key ? "opacity-80" : "opacity-0"
            }`}
          />
        ))}
        <AnimatePresence initial={false}>
          {/* 1. Terminal Window (Typing / Booting Phase) */}
          {!isBooted ? (
            <motion.div
              key="terminal-window"
              initial={{ opacity: 0, scale: 0.985 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.985 }}
              transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
              className={`relative z-10 col-start-1 row-start-1 w-full rounded-xl border overflow-hidden font-mono flex flex-col shadow-2xl transition-colors duration-300 ${
                isLight
                  ? "border-slate-300 bg-slate-50 text-slate-800"
                  : "border-neutral-800 bg-[#0c0d10] text-neutral-200"
              }`}
            >
              {/* Terminal Header (30px, matches JFrame titlebar) */}
              <div
                className={`flex items-center justify-between border-b px-3 h-[30px] shrink-0 transition-colors duration-300 ${
                  isLight ? "border-slate-200 bg-slate-100" : "border-neutral-800/80 bg-[#14161b]"
                }`}
              >
                <div className="flex items-center gap-1.5">
                  <span className="h-2.5 w-2.5 rounded-full bg-red-500/85" />
                  <span className="h-2.5 w-2.5 rounded-full bg-amber-400/85" />
                  <span className="h-2.5 w-2.5 rounded-full bg-emerald-500/85" />
                  <span
                    className={`ml-1.5 text-[11px] font-medium ${
                      isLight ? "text-slate-600" : "text-neutral-400"
                    }`}
                  >
                    neutron — bash
                  </span>
                </div>
                <TerminalIcon
                  className={`h-3.5 w-3.5 ${isLight ? "text-slate-400" : "text-neutral-500"}`}
                />
              </div>

              {/* Terminal Body: matches Emulator 4:3 canvas + menubar + statusbar height */}
              <div className="w-full flex flex-col">
                <div className="w-full aspect-[4/3] p-4 sm:p-5 text-[11.5px] sm:text-xs leading-relaxed select-none flex flex-col justify-start">
                  <div className="flex items-center gap-1.5 mb-3">
                    <span
                      className={`font-semibold ${
                        isLight ? "text-emerald-600" : "text-emerald-400"
                      }`}
                    >
                      ~/neutron $
                    </span>
                    <span
                      className={`font-medium ${isLight ? "text-slate-900" : "text-white"}`}
                    >
                      {terminalText}
                    </span>
                    {appState === "typing" && (
                      <motion.span
                        animate={{ opacity: [1, 0] }}
                        transition={{ repeat: Infinity, duration: 0.7 }}
                        className={`inline-block w-1.5 h-3.5 ${
                          isLight ? "bg-slate-800" : "bg-cyan-400"
                        }`}
                      />
                    )}
                  </div>

                  <div
                    className={`space-y-1.5 font-normal ${
                      isLight ? "text-slate-600" : "text-neutral-400"
                    }`}
                  >
                    {bootLogs.map((log, idx) => {
                      if (!log) return null;
                      const isDone = log.startsWith("Launching");
                      return (
                        <motion.div
                          initial={{ opacity: 0, y: 3 }}
                          animate={{ opacity: 1, y: 0 }}
                          transition={{ duration: 0.16, ease: "easeOut" }}
                          key={idx}
                          className="flex items-center gap-2"
                        >
                          <span
                            className={`shrink-0 font-bold ${
                              isDone
                                ? isLight
                                  ? "text-emerald-600"
                                  : "text-emerald-400"
                                : isLight
                                  ? "text-cyan-600"
                                  : "text-cyan-400"
                            }`}
                          >
                            {isDone ? "✓" : "▸"}
                          </span>
                          <span className={isDone ? (isLight ? "text-slate-900 font-medium" : "text-neutral-200 font-medium") : ""}>
                            {log}
                          </span>
                        </motion.div>
                      );
                    })}
                  </div>
                </div>
                {/* Spacer matching Emulator MenuBar (24px) + StatusBar (26px) so frame height stays 1:1 */}
                <div
                  className={`h-[50px] px-3 border-t flex items-center justify-between text-[10px] ${
                    isLight
                      ? "border-slate-200 bg-slate-100/70 text-slate-500"
                      : "border-neutral-800/80 bg-[#111318] text-neutral-500"
                  }`}
                >
                  <span>{appState === "typing" ? "Waiting for command" : "Booting runtime"}</span>
                  <span>JDK 17 · MIDP 2.0</span>
                </div>
              </div>
            </motion.div>
          ) : (
            /* 2. Swing Emulator JFrame Window */
            <motion.div
              key="emulator-window"
              initial={{ opacity: 0, scale: 0.985 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.985 }}
              transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
              className={`relative z-10 col-start-1 row-start-1 w-full rounded-xl border ${activeTheme.borderColor} ${activeTheme.windowBg} ${activeTheme.textColor} shadow-2xl flex flex-col select-none overflow-hidden`}
            >
              {/* A. JFrame Window Title Bar (30px) */}
              <div
                className={`flex items-center justify-between px-3 h-[30px] ${activeTheme.titleBarBg} border-b ${activeTheme.borderColor} shrink-0`}
              >
                <div className="flex items-center gap-1.5">
                  <Image
                    src={logoImg}
                    alt="Neutron Logo"
                    className="h-3.5 w-3.5 object-contain shrink-0"
                    width={14}
                    height={14}
                  />
                  <span className="text-[11px] font-bold tracking-wide font-sans truncate">
                    Neutron
                  </span>
                </div>

                <div className="flex items-center gap-1">
                  <span className="p-0.5 text-neutral-400/70" aria-hidden="true">
                    <Minimize2 className="h-2.5 w-2.5" />
                  </span>
                  <span className="p-0.5 text-neutral-400/70" aria-hidden="true">
                    <Square className="h-2 w-2" />
                  </span>
                  <button
                    type="button"
                    onClick={replayIntro}
                    className="p-0.5 hover:bg-red-500/80 hover:text-white rounded text-neutral-400 transition-colors"
                    title="Replay Intro"
                    aria-label="Replay Intro"
                  >
                    <X className="h-2.5 w-2.5" />
                  </button>
                </div>
              </div>

              {/* B. JMenuBar (24px) */}
              <div
                ref={menuRef}
                className={`flex items-center gap-1 px-2 h-[24px] ${activeTheme.menuBarBg} border-b ${activeTheme.borderColor} text-[11px] font-medium font-sans shrink-0 relative z-30`}
              >
                {/* Run */}
                <div className="relative">
                  <button
                    type="button"
                    onClick={() => setActiveMenu(activeMenu === "run" ? null : "run")}
                    className={`px-2 py-0.5 rounded hover:bg-neutral-500/20 transition-colors ${
                      activeMenu === "run" ? "bg-neutral-500/20" : ""
                    }`}
                  >
                    Run
                  </button>
                  {activeMenu === "run" && (
                    <div
                      className={`absolute left-0 mt-1 w-32 rounded-lg border ${activeTheme.borderColor} ${activeTheme.dropdownBg} shadow-xl p-1 text-[11px] flex flex-col gap-0.5`}
                    >
                      <button
                        type="button"
                        onClick={() => {
                          setIsFileChooserOpen(true);
                          setActiveMenu(null);
                        }}
                        className={`w-full text-left px-2 py-1 rounded ${activeTheme.textColor} ${activeTheme.dropdownHover} transition-colors`}
                      >
                        Run JAR File
                      </button>
                    </div>
                  )}
                </div>

                {/* Config */}
                <div className="relative">
                  <button
                    type="button"
                    onClick={() => setActiveMenu(activeMenu === "config" ? null : "config")}
                    className={`px-2 py-0.5 rounded hover:bg-neutral-500/20 transition-colors ${
                      activeMenu === "config" ? "bg-neutral-500/20" : ""
                    }`}
                  >
                    Config
                  </button>
                  {activeMenu === "config" && (
                    <div
                      className={`absolute left-0 mt-1 w-44 rounded-lg border ${activeTheme.borderColor} ${activeTheme.dropdownBg} shadow-xl p-1 text-[11px] flex flex-col gap-0.5`}
                    >
                      <button
                        type="button"
                        onClick={() => {
                          toggleVirtualKeypad(!showVirtualKeypad, true);
                          setActiveMenu(null);
                        }}
                        className={`w-full flex items-center justify-between px-2 py-1 rounded ${activeTheme.textColor} ${activeTheme.dropdownHover} transition-colors`}
                      >
                        <span className="flex items-center gap-1.5">
                          <Check className={`h-3 w-3 ${showVirtualKeypad ? "opacity-100 text-emerald-500" : "opacity-0"}`} />
                          Virtual Buttons
                        </span>
                        <span className="text-[9px] text-neutral-400 font-mono">Ctrl+B</span>
                      </button>
                      <div className={`my-0.5 border-t ${activeTheme.borderColor}`} />
                      {(["nearest", "scanlines", "lcd"] as const).map((filter) => (
                        <button
                          key={filter}
                          type="button"
                          onClick={() => {
                            setGraphicsFilter(filter);
                            setActiveMenu(null);
                          }}
                          className={`w-full flex items-center gap-1.5 px-2 py-1 rounded capitalize ${activeTheme.textColor} ${activeTheme.dropdownHover} transition-colors`}
                        >
                          <Check className={`h-3 w-3 ${graphicsFilter === filter ? "opacity-100 text-primary" : "opacity-0"}`} />
                          {filter === "lcd" ? "LCD Grid" : filter === "scanlines" ? "CRT Scanlines" : "Nearest Neighbor"}
                        </button>
                      ))}
                      <div className={`my-0.5 border-t ${activeTheme.borderColor}`} />
                      {(["dracula", "dark", "light"] as const).map((t) => (
                        <button
                          key={t}
                          type="button"
                          onClick={() => {
                            setUiThemeState(t);
                            setActiveMenu(null);
                          }}
                          className={`w-full flex items-center gap-1.5 px-2 py-1 rounded capitalize ${activeTheme.textColor} ${activeTheme.dropdownHover} transition-colors`}
                        >
                          <Check className={`h-3 w-3 ${uiTheme === t ? "opacity-100 text-primary" : "opacity-0"}`} />
                          Theme: {t}
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                {/* Controls */}
                <span className="px-2 py-0.5 text-neutral-400 select-none cursor-default font-medium">
                  Controls
                </span>

                {/* Misc */}
                <div className="relative">
                  <button
                    type="button"
                    onClick={() => setActiveMenu(activeMenu === "misc" ? null : "misc")}
                    className={`px-2 py-0.5 rounded hover:bg-neutral-500/20 transition-colors ${
                      activeMenu === "misc" ? "bg-neutral-500/20" : ""
                    }`}
                  >
                    Misc
                  </button>
                  {activeMenu === "misc" && (
                    <div
                      className={`absolute left-0 mt-1 w-36 rounded-lg border ${activeTheme.borderColor} ${activeTheme.dropdownBg} shadow-xl p-1 text-[11px] flex flex-col gap-0.5`}
                    >
                      <button
                        type="button"
                        onClick={() => {
                          setIsAboutOpen(true);
                          setIsSystemInfoOpen(false);
                          setActiveMenu(null);
                        }}
                        className={`w-full text-left px-2 py-1 rounded ${activeTheme.textColor} ${activeTheme.dropdownHover}`}
                      >
                        About
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setIsSystemInfoOpen(true);
                          setIsAboutOpen(false);
                          setActiveMenu(null);
                        }}
                        className={`w-full text-left px-2 py-1 rounded ${activeTheme.textColor} ${activeTheme.dropdownHover}`}
                      >
                        System Info
                      </button>
                      <Link
                        href="/docs"
                        onClick={() => setActiveMenu(null)}
                        className={`w-full text-left px-2 py-1 rounded block ${activeTheme.textColor} ${activeTheme.dropdownHover}`}
                      >
                        Docs Help
                      </Link>
                    </div>
                  )}
                </div>
              </div>

              {/* C. JFrame Canvas Content Area (4:3) */}
              <div className="w-full aspect-[4/3] bg-neutral-950 relative overflow-hidden shrink-0">
                <AnimatePresence initial={false}>
                  {appState === "launcher" && (
                    <motion.div
                      key="launcher"
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      exit={{ opacity: 0 }}
                      transition={{ duration: 0.2, ease: "easeOut" }}
                      className={`absolute inset-0 w-full h-full flex flex-col justify-between font-sans text-xs transition-colors duration-300 ${
                        uiTheme === "light"
                          ? "bg-slate-50 text-slate-800"
                          : uiTheme === "dark"
                            ? "bg-[#181818] text-[#fafafa]"
                            : "bg-[#1e1f29] text-[#f8f8f2]"
                      }`}
                    >
                      <div
                        className={`px-2 py-0.5 border-b flex justify-between items-center text-[9px] font-mono ${
                          uiTheme === "light"
                            ? "bg-slate-100 border-slate-200 text-slate-500"
                            : uiTheme === "dark"
                              ? "bg-neutral-900 border-neutral-800 text-neutral-400"
                              : "bg-[#1a1b23] border-[#2a2c3a] text-neutral-400"
                        }`}
                      >
                        <span>Neutron v1.5.0</span>
                        <span>MIDP 2.0</span>
                      </div>

                      <div className="flex flex-col items-center justify-center p-4 text-center gap-1.5 flex-1">
                        <p className="text-[11px] font-bold">No MIDlet Loaded</p>
                        <p className="text-[9px] max-w-[220px] opacity-75">
                          Use Run &gt; Run JAR File or pick a game below.
                        </p>
                      </div>
                    </motion.div>
                  )}

                  {appState === "gameplay" && (
                    <motion.div
                      key="gameplay"
                      initial={{ opacity: 0 }}
                      animate={{ opacity: 1 }}
                      exit={{ opacity: 0 }}
                      transition={{ duration: 0.22, ease: "easeOut" }}
                      className="absolute inset-0 w-full h-full flex flex-col justify-between"
                    >
                      <div className="relative w-full h-full overflow-hidden bg-black flex items-center justify-center">
                        <AnimatePresence initial={false}>
                          <motion.div
                            key={selectedAppId}
                            initial={{ opacity: 0, scale: 1.05 }}
                            animate={{ opacity: 1, scale: 1 }}
                            exit={{ opacity: 0, scale: 0.96 }}
                            transition={{ duration: 0.6, ease: [0.22, 1, 0.36, 1] }}
                            style={{ willChange: "transform, opacity" }}
                            className="w-full h-full absolute inset-0 select-none pointer-events-none"
                            onContextMenu={(e) => e.preventDefault()}
                          >
                            <video
                              key={selectedAppId}
                              autoPlay
                              loop
                              muted
                              playsInline
                              preload="auto"
                              draggable={false}
                              onContextMenu={(e) => e.preventDefault()}
                              aria-label={gameNames[selectedAppId] || "Ninja School Offline"}
                              className="w-full h-full object-cover select-none pointer-events-none"
                              style={{
                                imageRendering: "pixelated",
                                WebkitTouchCallout: "none",
                                WebkitUserSelect: "none",
                              }}
                            >
                              <source
                                src={(gameVideos[selectedAppId] || gameVideos.ninja_offline).webm}
                                type="video/webm"
                              />
                              <source
                                src={(gameVideos[selectedAppId] || gameVideos.ninja_offline).mp4}
                                type="video/mp4"
                              />
                            </video>
                          </motion.div>
                        </AnimatePresence>

                        {graphicsFilter === "scanlines" && (
                          <div className="absolute inset-0 pointer-events-none opacity-45 bg-[linear-gradient(to_bottom,rgba(0,0,0,0.4)_50%,transparent_50%)] bg-[length:100%_2px] z-10" />
                        )}

                        {graphicsFilter === "lcd" && (
                          <div className="absolute inset-0 pointer-events-none opacity-35 bg-[linear-gradient(to_right,rgba(0,0,0,0.3)_1px,transparent_1px),linear-gradient(to_bottom,rgba(0,0,0,0.3)_1px,transparent_1px)] bg-[length:3px_3px] z-10" />
                        )}

                        {/* Subtle screen reflection */}
                        <div className="absolute inset-0 pointer-events-none bg-gradient-to-tr from-transparent via-white/[0.02] to-white/[0.05] z-15" />

                        {/* Top MIDlet switch pill */}
                        <AnimatePresence>
                          {gameBanner && (
                            <motion.div
                              key={gameBanner}
                              initial={{ opacity: 0, y: -8, scale: 0.96 }}
                              animate={{ opacity: 1, y: 0, scale: 1 }}
                              exit={{ opacity: 0, y: -6, scale: 0.96 }}
                              transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
                              className="absolute top-2.5 left-1/2 -translate-x-1/2 z-20 pointer-events-none flex items-center gap-1.5 rounded-full border border-white/15 bg-black/80 px-2.5 py-0.5 text-[9.5px] font-mono text-white shadow-lg whitespace-nowrap"
                            >
                              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400 shrink-0" />
                              <span>{gameBanner}</span>
                            </motion.div>
                          )}
                        </AnimatePresence>

                        {/* OSD toast */}
                        <AnimatePresence>
                          {keypadOsdLabel && (
                            <motion.div
                              key={keypadOsdLabel}
                              initial={{ opacity: 0, y: 6, scale: 0.96 }}
                              animate={{ opacity: 1, y: 0, scale: 1 }}
                              exit={{ opacity: 0, y: 4, scale: 0.96 }}
                              transition={{ duration: 0.18 }}
                              className="absolute bottom-2.5 left-1/2 -translate-x-1/2 z-20 pointer-events-none flex items-center gap-1.5 rounded-full border border-white/15 bg-black/85 px-2.5 py-0.5 text-[9.5px] font-mono text-white shadow-lg whitespace-nowrap"
                            >
                              <Gamepad2 className="h-2.5 w-2.5 text-cyan-400 shrink-0" />
                              <span>{keypadOsdLabel}</span>
                            </motion.div>
                          )}
                        </AnimatePresence>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>

                {/* Modal 1: About Panel */}
                <AnimatePresence>
                  {isAboutOpen && (
                    <motion.div
                      initial={{ opacity: 0, scale: 0.95 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.95 }}
                      transition={{ duration: 0.16 }}
                      className="absolute inset-0 bg-black/75 flex items-center justify-center z-45 p-4"
                    >
                      <div
                        className={`w-[260px] rounded-lg border ${activeTheme.borderColor} ${activeTheme.windowBg} p-3 flex flex-col gap-2.5 text-xs shadow-2xl`}
                      >
                        <div className="flex items-center justify-between border-b pb-1.5 border-neutral-700/40">
                          <span className="font-bold flex items-center gap-1.5">
                            <Info className="h-3.5 w-3.5 text-primary" /> About Neutron
                          </span>
                          <button
                            type="button"
                            onClick={() => setIsAboutOpen(false)}
                            className="hover:bg-neutral-500/20 rounded p-0.5"
                          >
                            <X className="h-3.5 w-3.5" />
                          </button>
                        </div>
                        <div className="space-y-1 text-[11px] text-neutral-400">
                          <p className={`${activeTheme.textColor} font-bold text-xs`}>Neutron Emulator v1.5.0</p>
                          <p>
                            Vendor: <span className="font-semibold text-neutral-300">NSOMatrix</span>
                          </p>
                          <p>
                            CoreDev: <span className="font-semibold text-neutral-300">Manish K</span>
                          </p>
                          <p>Platform: Java SE / Swing GUI</p>
                          <p>License: LGPL v2.1 / Apache 2.0</p>
                        </div>
                        <button
                          type="button"
                          onClick={() => setIsAboutOpen(false)}
                          className="mt-1 w-full py-1 rounded bg-primary text-white text-[11px] font-semibold hover:bg-primary/90 active:scale-95 transition-transform"
                        >
                          OK
                        </button>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>

                {/* Modal 2: System Info Panel */}
                <AnimatePresence>
                  {isSystemInfoOpen && (
                    <motion.div
                      initial={{ opacity: 0, scale: 0.95 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.95 }}
                      transition={{ duration: 0.16 }}
                      className="absolute inset-0 bg-black/75 flex items-center justify-center z-45 p-4"
                    >
                      <div
                        className={`w-[270px] rounded-lg border ${activeTheme.borderColor} ${activeTheme.windowBg} p-3 flex flex-col gap-2 text-xs shadow-2xl`}
                      >
                        <div className="flex items-center justify-between border-b pb-1.5 border-neutral-700/40">
                          <span className="font-bold flex items-center gap-1.5">
                            <Cpu className="h-3.5 w-3.5 text-cyan-400" /> System Properties
                          </span>
                          <button
                            type="button"
                            onClick={() => setIsSystemInfoOpen(false)}
                            className="hover:bg-neutral-500/20 rounded p-0.5"
                          >
                            <X className="h-3.5 w-3.5" />
                          </button>
                        </div>
                        <div className="max-h-[160px] overflow-y-auto font-mono text-[10px] text-neutral-400 space-y-1.5 pr-1">
                          <div className="flex justify-between border-b border-neutral-800/40 pb-0.5">
                            <span className="text-neutral-500">java.version</span>
                            <span className="text-neutral-200">17.0.13 (LTS)</span>
                          </div>
                          <div className="flex justify-between border-b border-neutral-800/40 pb-0.5">
                            <span className="text-neutral-500">os.name</span>
                            <span className="text-neutral-200">Linux / X11</span>
                          </div>
                          <div className="flex justify-between border-b border-neutral-800/40 pb-0.5">
                            <span className="text-neutral-500">swing.defaultlaf</span>
                            <span className="text-neutral-200">FlatLaf Dracula</span>
                          </div>
                          <div className="flex justify-between border-b border-neutral-800/40 pb-0.5">
                            <span className="text-neutral-500">max.heap.memory</span>
                            <span className="text-neutral-200">512 MB</span>
                          </div>
                          <div className="flex justify-between pb-0.5">
                            <span className="text-neutral-500">active.threads</span>
                            <span className="text-neutral-200">4 (EDT + 3 VM)</span>
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => setIsSystemInfoOpen(false)}
                          className="mt-1.5 w-full py-1 rounded bg-primary text-white text-[11px] font-semibold hover:bg-primary/90 active:scale-95 transition-transform"
                        >
                          Close
                        </button>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>

                {/* Modal 3: JFileChooser Dialog */}
                <AnimatePresence>
                  {isFileChooserOpen && (
                    <motion.div
                      initial={{ opacity: 0, scale: 0.95 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.95 }}
                      transition={{ duration: 0.16 }}
                      className="absolute inset-0 bg-black/75 flex items-center justify-center z-45 p-4"
                    >
                      <div
                        className={`w-[280px] rounded-lg border ${activeTheme.borderColor} ${activeTheme.windowBg} p-3 flex flex-col gap-2 text-xs shadow-2xl`}
                      >
                        <div className="flex items-center justify-between border-b pb-1.5 border-neutral-700/40">
                          <span className="font-bold flex items-center gap-1.5">
                            <Folder className="h-3.5 w-3.5 text-primary" />
                            Open MIDlet Archive
                          </span>
                          <button
                            type="button"
                            onClick={() => setIsFileChooserOpen(false)}
                            className="hover:bg-neutral-500/20 rounded p-0.5"
                          >
                            <X className="h-3.5 w-3.5" />
                          </button>
                        </div>

                        <div
                          className={`rounded border p-1 max-h-[140px] overflow-y-auto space-y-0.5 transition-colors duration-300 ${
                            uiTheme === "light"
                              ? "bg-slate-100 border-slate-200"
                              : "bg-neutral-950/80 border-neutral-800/80"
                          }`}
                        >
                          {jarFiles.map((file) => {
                            const isSelected = selectedAppId === file.id;
                            return (
                              <div
                                key={file.id}
                                onClick={() => setSelectedAppId(file.id)}
                                className={`flex items-center justify-between px-2 py-1 rounded cursor-pointer text-[10px] font-mono transition-colors border ${
                                  isSelected
                                    ? uiTheme === "light"
                                      ? "bg-blue-600/10 text-blue-600 border-blue-600/30 font-semibold"
                                      : "bg-cyan-500/10 text-cyan-400 border-cyan-500/30 font-semibold"
                                    : uiTheme === "light"
                                      ? "text-slate-700 hover:text-slate-900 hover:bg-slate-200/60 border-transparent"
                                      : "text-neutral-400 hover:text-neutral-100 hover:bg-neutral-900/60 border-transparent"
                                }`}
                              >
                                <span className="flex items-center gap-1.5 truncate">
                                  <FileArchive
                                    className={`h-3 w-3 shrink-0 ${
                                      isSelected
                                        ? uiTheme === "light"
                                          ? "text-blue-600"
                                          : "text-cyan-400"
                                        : uiTheme === "light"
                                          ? "text-slate-400"
                                          : "text-neutral-500"
                                    }`}
                                  />
                                  <span className="truncate">{file.filename}</span>
                                </span>
                                <span
                                  className={`text-[9px] font-sans shrink-0 ml-2 ${
                                    uiTheme === "light" ? "text-slate-400" : "text-neutral-500"
                                  }`}
                                >
                                  {file.size}
                                </span>
                              </div>
                            );
                          })}
                        </div>

                        <div className="flex justify-end gap-1.5 mt-1">
                          <button
                            type="button"
                            onClick={() => setIsFileChooserOpen(false)}
                            className={`px-3 py-1 rounded border text-[10px] transition-colors ${
                              uiTheme === "light"
                                ? "border-slate-300 text-slate-700 hover:bg-slate-100/80"
                                : "border-neutral-700 text-neutral-300 hover:bg-neutral-800"
                            }`}
                          >
                            Cancel
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setIsFileChooserOpen(false);
                              setAppState("gameplay");
                              flashGameBanner(gameNames[selectedAppId] || "Neutron MIDlet");
                            }}
                            className={`px-4 py-1 rounded text-white text-[10px] font-semibold hover:opacity-90 active:scale-95 transition-transform ${
                              uiTheme === "light"
                                ? "bg-blue-600"
                                : uiTheme === "dracula"
                                  ? "bg-[#bd93f9]"
                                  : "bg-primary"
                            }`}
                          >
                            Open
                          </button>
                        </div>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>

              {/* D. Retractable On-Screen Virtual Buttons Drawer */}
              <div
                className={`grid shrink-0 transition-[grid-template-rows,opacity] duration-200 ease-out ${
                  showVirtualKeypad
                    ? "grid-rows-[1fr] opacity-100"
                    : "grid-rows-[0fr] opacity-0 pointer-events-none"
                }`}
                aria-hidden={!showVirtualKeypad}
              >
                <div className="overflow-hidden min-h-0">
                  <VirtualKeypadPanel
                    theme={activeTheme}
                    activeKey={activeVirtualKey}
                    onPressKey={handleManualVirtualKeyPress}
                    onClose={() => toggleVirtualKeypad(false, true)}
                  />
                </div>
              </div>

              {/* E. SwingStatusBar (26px) */}
              <div
                className={`px-3 h-[26px] ${activeTheme.titleBarBg} border-t ${activeTheme.borderColor} text-[9.5px] flex items-center justify-between text-neutral-400 font-mono shrink-0`}
              >
                <div className="flex items-center gap-1.5 truncate max-w-[260px]">
                  <span className="flex h-1.5 w-1.5 rounded-full bg-emerald-500 animate-pulse shrink-0" />
                  <span className="truncate">
                    {statusNotice
                      ? statusNotice
                      : appState === "gameplay"
                        ? `Running: ${gameNames[selectedAppId] || "Ninja School Offline"} (1.0x)`
                        : "Launcher active."}
                  </span>
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  <span>320×240</span>
                </div>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    </div>
  );
}
