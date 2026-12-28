# Cinematic Chests wiki

This branch (`gh-pages`) is the source of the wiki at https://gussifruits.github.io/cinematic-chests/. It shares the
repository with the mod but none of its history.

Pages are Markdown, built by GitHub Pages with the Just the Docs theme. Each page's front matter sets its title and its
place in the sidebar (`nav_order`, and `parent` for pages under a section).

To preview locally: `bundle exec jekyll serve` with the `github-pages` and `jekyll-remote-theme` gems, or just push and
let GitHub Pages build it.
