# Database changes

Flyway runs every `.sql` file here once, in order, when the app starts.

- Name files with the date and time, so two members never pick the same number: `V20270102_1530__create_album.sql`
- Never edit a file after it is merged. Add a new one instead.
