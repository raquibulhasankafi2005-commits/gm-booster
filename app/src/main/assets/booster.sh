#!/system/bin/sh
# Runs as adb shell. Accepts only fixed commands written by the app.
D=/sdcard/Android/data/com.rhk.booster/files
S=/data/local/tmp/booster_state
P=/data/local/tmp/booster_pid
old=$(cat $P 2>/dev/null)
[ -n "$old" ] && grep -q booster.sh /proc/$old/cmdline 2>/dev/null && kill $old
echo $$ > $P
rm -f $D/cmd

put() {
  if [ -z "$2" ] || [ "$2" = null ]; then settings delete system $1
  else settings put system $1 "$2"; fi
}

while true; do
  touch $D/alive
  if [ -f $D/cmd ]; then
    read -r action pkg hz < $D/cmd
    rm -f $D/cmd
    {
      case "$action" in
        overlay)
          appops set com.rhk.booster SYSTEM_ALERT_WINDOW allow
          echo "Overlay permission granted" ;;
        boost)
          [ -f $S ] || { settings get system peak_refresh_rate; settings get system min_refresh_rate; } > $S
          put peak_refresh_rate "$hz"
          put min_refresh_rate "$hz"
          cmd power set-fixed-performance-mode-enabled true
          cmd game mode performance "$pkg"
          am kill-all
          echo "BOOST done" ;;
        thermal)
          cmd thermalservice override-status 0
          echo "Thermal override ON" ;;
        restore)
          if [ -f $S ]; then
            { read -r peak; read -r min; } < $S
            put peak_refresh_rate "$peak"
            put min_refresh_rate "$min"
            rm -f $S
          fi
          cmd thermalservice reset
          cmd power set-fixed-performance-mode-enabled false
          cmd game mode standard "$pkg"
          echo "Restored" ;;
      esac
    } > $D/log 2>&1
  fi
  if [ -f $D/fps_on ]; then
    read -r game < $D/fps_on
    dumpsys SurfaceFlinger --timestats -dump | awk -v g="$game" '
      /^layerName = / { hit = index($0, g) > 0 }
      hit && /^totalFrames = / { n = $3 }
      hit && /^averageFPS = / && n > best { best = n; fps = $3 }
      END { if (best) printf "%.0f\n", fps }' > $D/fps
    dumpsys SurfaceFlinger --timestats -clear -enable >/dev/null
  fi
  sleep 1
done
