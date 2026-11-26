CSS describes how HTML looks. A CSS **rule** has a selector, which picks elements, and declarations, which style them:

```
h1 {
  color: #b4512c;
  font-size: 2rem;
}
```

## Selectors

- `p` selects every paragraph (type selector).
- `.note` selects every element with `class="note"` (class selector).
- `#menu` selects the one element with `id="menu"` (id selector).
- `nav a` selects links inside a nav element (descendant selector).

When two rules disagree, the more **specific** selector wins: id beats class, class beats type. If they are equally specific, the rule that comes later wins.

## The box model

Every element is a rectangle made of four layers, from the inside out:

1. **Content**: the text or image.
2. **Padding**: space inside the border.
3. **Border**: the visible edge.
4. **Margin**: space outside the border, between this box and its neighbours.

```
.card {
  padding: 16px;
  border: 1px solid #ddd;
  margin-bottom: 24px;
}
```

## A useful default

By default `width` only counts the content, so padding and border make a box wider than you expect. Most projects add this rule once:

```
* {
  box-sizing: border-box;
}
```

Now `width: 300px` means the whole box, including padding and border, is 300 pixels wide.

## Try it

Give the paragraphs on your first page a class, add a `<style>` block in the head and experiment with padding, border and margin. The browser's developer tools (right-click → Inspect) show each layer of the box in colour.
