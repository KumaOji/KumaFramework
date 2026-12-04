'use strict';

(() => {
  const trigger = document.getElementById('open-workspace-jump');
  const dialog = document.getElementById('workspace-jump');
  const query = document.getElementById('workspace-jump-query');
  const results = document.getElementById('workspace-jump-results');
  const empty = document.getElementById('workspace-jump-empty');
  const destinations = Array.from(results.querySelectorAll('a'), link => ({
    link,
    item: link.closest('li'),
    searchable: `${link.textContent} ${link.dataset.keywords}`.toLocaleLowerCase(),
  }));

  function updateResults() {
    const terms = query.value.toLocaleLowerCase().trim().split(/\s+/);
    for (const { item, searchable } of destinations) {
      item.hidden = !terms.every(term => searchable.includes(term));
    }
    empty.hidden = destinations.some(({ item }) => !item.hidden);
  }

  function openJump() {
    if (!dialog.open) {
      const currentHash = location.hash || '#overview';
      for (const { link } of destinations) {
        if (link.hash === currentHash) link.setAttribute('aria-current', 'page');
        else link.removeAttribute('aria-current');
      }
      query.value = '';
      updateResults();
      dialog.showModal();
    }
    query.focus();
  }

  trigger.addEventListener('click', openJump);
  query.addEventListener('input', updateResults);

  document.addEventListener('keydown', event => {
    if (event.defaultPrevented || event.isComposing || event.altKey || event.shiftKey ||
        !(event.ctrlKey || event.metaKey) || event.key.toLowerCase() !== 'k') return;
    if (document.querySelector('dialog[open]:not(#workspace-jump)')) return;
    event.preventDefault();
    openJump();
  });

  dialog.addEventListener('keydown', event => {
    if (event.isComposing || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    if (event.key === 'Escape') {
      event.preventDefault();
      dialog.close();
      return;
    }
    const links = destinations.filter(({ item }) => !item.hidden).map(({ link }) => link);
    if (!links.length) return;
    const index = links.indexOf(event.target);

    if (event.target === query && event.key === 'Enter') {
      event.preventDefault();
      links[0].click();
    } else if (event.key === 'ArrowDown' && (event.target === query || index >= 0)) {
      event.preventDefault();
      links[Math.min(index + 1, links.length - 1)].focus();
    } else if (event.key === 'ArrowUp' && (event.target === query || index >= 0)) {
      event.preventDefault();
      if (event.target === query) links.at(-1).focus();
      else (links[index - 1] || query).focus();
    }
  });

  results.addEventListener('click', event => {
    const link = event.target.closest('a');
    if (!link || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
    event.preventDefault();
    dialog.close();
    const focusDestination = () => {
      const page = document.querySelector('.page:not([hidden])');
      const title = page.querySelector('[role="tabpanel"]:not([hidden]) h2') || page.querySelector('h1');
      if (title) {
        title.tabIndex = -1;
        title.focus({ preventScroll: true });
      }
      window.scrollTo(0, 0);
    };
    if (location.hash === link.hash) {
      focusDestination();
    } else {
      window.addEventListener('hashchange', focusDestination, { once: true });
      location.hash = link.hash;
    }
  });
})();
