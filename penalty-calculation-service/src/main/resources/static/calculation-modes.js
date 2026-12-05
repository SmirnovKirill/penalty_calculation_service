await loadCalculationModes();

const tabs = [...document.querySelectorAll('[data-mode-tab]')];
const panels = tabs.map(tab => document.getElementById(tab.getAttribute('aria-controls')));
let activeTab = tabs.findIndex(tab => tab.getAttribute('aria-selected') === 'true');

function updateActionsHeight() {
  const actions = panels[activeTab].querySelector('.actions');
  document.documentElement.style.setProperty('--actions-height', `${actions.offsetHeight}px`);
}

function selectMode(index) {
  activeTab = index;
  tabs.forEach((tab, position) => {
    const selected = position === index;
    tab.setAttribute('aria-selected', selected);
    tab.tabIndex = selected ? 0 : -1;
    panels[position].hidden = !selected;
  });
  document.body.dataset.calculationMode = tabs[index].dataset.modeTab;
  updateActionsHeight();
}

tabs.forEach((tab, index) => {
  tab.disabled = false;
  tab.addEventListener('click', () => selectMode(index));
  tab.addEventListener('keydown', event => {
    const indices = {
      ArrowLeft: (index + tabs.length - 1) % tabs.length,
      ArrowRight: (index + 1) % tabs.length,
      Home: 0,
      End: tabs.length - 1,
    };
    if (!Object.hasOwn(indices, event.key)) return;
    event.preventDefault();
    selectMode(indices[event.key]);
    tabs[activeTab].focus();
  });
});

const observer = new ResizeObserver(updateActionsHeight);
for (const panel of panels) observer.observe(panel.querySelector('.actions'));
selectMode(activeTab);

async function loadCalculationModes() {
  try {
    const fragments = [...document.querySelectorAll('[data-mode-source]')];
    await Promise.all(fragments.map(loadModeFragment));
    await Promise.all([import('./pp392/pp392-form.js'), import('./mer-decision/mer-decision-form.js')]);
  } catch (error) {
    document.getElementById('mode-load-error').hidden = false;
    throw error;
  }
}

async function loadModeFragment(placeholder) {
  const path = placeholder.dataset.modeSource;
  const response = await fetch(path);
  if (!response.ok) throw Error(`Не удалось загрузить ${path}`);
  placeholder.insertAdjacentHTML('beforebegin', await response.text());
  placeholder.remove();
}
