# Tailwind / Styling Rules

## Utility-first

- All styling via Tailwind utility classes. No new CSS modules / styled-components / emotion / SCSS without team agreement.
- Global resets and design-token CSS variables live in `src/index.css`. Don't add other global styles.
- No inline `style={{ ... }}` for things Tailwind covers (color, spacing, typography). Inline `style` is OK only for dynamic values that can't be expressed as classes (e.g. a runtime-computed transform).

## Conditional classes

For one or two simple flags, a template literal is fine:

```tsx
<button
  className={`rounded px-3 py-2 text-sm font-medium ${
    isPrimary ? 'bg-accent text-white hover:bg-accent-dark' : 'bg-bg-card text-text-primary'
  } ${isDisabled ? 'cursor-not-allowed opacity-50' : ''}`}
>
  ...
</button>
```

Once conditional logic spans more than two flags, extract a small helper or pull `clsx` (or equivalent) into `package.json` and document the choice. Don't reach for it speculatively.

## Design tokens

- Colors, spacing scale, font sizes, radii, shadows live in `tailwind.config.ts`.
- The current palette uses semantic tokens like `bg-bg-body`, `bg-bg-card`, `text-text-primary`, `text-text-secondary`, `accent`, `accent-light`, `accent-dark`. Use those instead of raw `gray-800` / `indigo-500` etc.
- **No hardcoded hex colors in JSX or CSS.** Add a token to `tailwind.config.ts` and use it.

## Class ordering

Follow Tailwind's recommended ordering (or run `prettier-plugin-tailwindcss`, which is already in `package.json`):

1. Layout (`flex`, `grid`, `block`, `hidden`)
2. Positioning (`absolute`, `relative`, `top-0`)
3. Box model (`w-`, `h-`, `p-`, `m-`, `border`)
4. Typography (`text-`, `font-`, `leading-`)
5. Visual (`bg-`, `shadow-`, `rounded-`)
6. State (`hover:`, `focus:`, `disabled:`)

## Responsive and dark mode

- Mobile-first. Plain classes are mobile; `sm:` `md:` `lg:` `xl:` add larger-screen styles on top.
- The current `tailwind.config.ts` does not enable dark mode. If introducing it, add `darkMode: 'class'` to the config and gate variants behind `dark:`. Never two separate components.

## Accessibility through styling

- Don't remove focus styles without replacing them. `focus:outline-none` only paired with `focus:ring-2 focus:ring-offset-2 focus:ring-accent` (or equivalent token).
- Color contrast: rely on the design tokens, which should already meet WCAG AA. If inventing a new color combo, verify contrast.

## Don't

- Don't add new global CSS beyond `index.css`.
- Don't hardcode `#hex` colors.
- Don't use `!important` (`!`) — restructure or raise specificity properly.
- Don't write a custom CSS class when a utility chain works.
- Don't ship inline `style` for static values.
