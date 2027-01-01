# Brief: a "new version" notice in the app

Ofir's words, in the order they came (2027-01-01). What Cheff, the Claude session Ofir talked it over
with, said in between is marked as Cheff's: none of it is Ofir's wording.

> cheff, can we add update feature for the Zormim app and Astryxbook?

Cheff's: three options for Astryxbook, as given to Ofir:

1. A "new version" notice (Cheff's pick). The app checks GitHub at most once a day and shows a button
   that opens the new release, which you install as now. It needs no new permission, and there'd be a
   switch to turn the check off. Each check tells GitHub the phone's IP address.
2. Full in-app update. The app also downloads the new version and starts installing it. You'd allow
   "install unknown apps" for AstryxBook once. Android still refuses any file not signed with the
   app's key. It's more work and more to test, and saves a step each time.
3. Leave it. The README already points people to Obtainium, which keeps it updated.

Ofir's answer:

> yes, start Tal and Dor with your picks and use opus 5.6 high

Tal and Dor are the Claude sessions that build it, Dor for Astryxbook.

The choices made while building it, with who made them: `docs/decisions/0015-new-version-notice.md`.
