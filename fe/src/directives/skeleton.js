// Mask existing content without replacing nodes or changing its responsive layout.
const original = new WeakMap()
function update(element, { value }) {
  if (value) {
    if (!original.has(element)) {
      original.set(
        element,
        Object.fromEntries(
          ['inert', 'aria-hidden', 'aria-busy'].map((name) => [name, element.getAttribute(name)]),
        ),
      )
    }
    element.classList.add('skeleton-content')
    element.setAttribute('inert', '')
    element.setAttribute('aria-hidden', 'true')
    element.setAttribute('aria-busy', 'true')
  } else if (original.has(element)) {
    element.classList.remove('skeleton-content')
    for (const [name, saved] of Object.entries(original.get(element))) {
      if (saved === null) element.removeAttribute(name)
      else element.setAttribute(name, saved)
    }
    original.delete(element)
  }
}
export const vSkeleton = { mounted: update, updated: update }
