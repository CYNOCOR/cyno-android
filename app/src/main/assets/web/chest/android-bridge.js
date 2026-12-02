// Android WebView bridge for the exact PC Chest UI (index.html + brain.js + particles.js + games.js).
(function () {
  if (!window.CynoAndroid) return;

  // Add Full Screen & Cyno Control buttons to the top-right pill bar.
  const pills = document.querySelector('.topbar .pills');
  if (pills) {
    const fsBtn = document.createElement('button');
    fsBtn.className = 'android-ctrl-btn icon-only';
    fsBtn.title = 'Toggle Full Screen';
    fsBtn.setAttribute('aria-label', 'Toggle Full Screen');
    fsBtn.innerHTML = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3"/></svg>';
    fsBtn.addEventListener('click', () => window.CynoAndroid.toggleFullScreen());

    const ctrlBtn = document.createElement('button');
    ctrlBtn.className = 'android-ctrl-btn';
    ctrlBtn.innerHTML = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="4" y1="6" x2="20" y2="6"/><circle cx="9" cy="6" r="2"/><line x1="4" y1="12" x2="20" y2="12"/><circle cx="15" cy="12" r="2"/><line x1="4" y1="18" x2="20" y2="18"/><circle cx="10" cy="18" r="2"/></svg><span>Control</span>';
    ctrlBtn.addEventListener('click', () => window.CynoAndroid.openControl());

    pills.appendChild(fsBtn);
    pills.appendChild(ctrlBtn);
  }

  // Add subtle bottom text-ask bar for silent/typed questions.
  const shell = document.querySelector('.shell');
  if (shell) {
    const form = document.createElement('form');
    form.className = 'android-ask-bar';
    form.innerHTML = `
      <input type="text" placeholder="Ask Cynobot by typing…" autocomplete="off" />
      <button type="submit" aria-label="Send">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
      </button>
    `;
    const input = form.querySelector('input');
    form.addEventListener('submit', (e) => {
      e.preventDefault();
      const q = (input.value || '').trim();
      if (!q) return;
      input.value = '';
      input.blur();
      window.CynoAndroid.askText(q);
    });
    shell.appendChild(form);
  }
})();
