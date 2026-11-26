An HTML page is a tree of **elements**. Most elements have an opening tag, content and a closing tag: `<p>Hello</p>`.

## The skeleton

Every page starts like this:

```
<!doctype html>
<html lang="en">
  <head>
    <meta charset="utf-8">
    <title>My first page</title>
  </head>
  <body>
    <h1>Hello, web</h1>
    <p>This is my first page.</p>
  </body>
</html>
```

The **head** holds information about the page (title, character set, stylesheets). The **body** holds what visitors see.

## Elements you will use every day

- `<h1>` to `<h6>`: headings, from most to least important. Use one h1 per page.
- `<p>`: a paragraph of text.
- `<a href="https://example.com">`: a link.
- `<img src="cat.jpg" alt="A sleeping cat">`: an image; always describe it in `alt`.
- `<ul>` and `<li>`: a bulleted list.

## Try it

1. Save the skeleton above as `index.html`.
2. Open the file in your browser (double-click it).
3. Add a list of three things you want to learn and a link to your favourite website.
4. Reload the page to see your changes.

## Good habits

- Indent nested elements so the structure is easy to read.
- Choose elements by meaning, not by look: a heading is `<h2>`, even if you want it small. Styling is the job of CSS, which comes next.
