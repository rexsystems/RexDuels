const root = "rexduels";

export const rexduels = {
  label: "RexDuels",
  items: [
    { label: "Overview", slug: root },
    {
      label: "Getting started",
      items: [
        { label: "Installation", slug: `${root}/getting-started/installation` },
        { label: "Requirements", slug: `${root}/getting-started/requirements` },
      ],
    },
    {
      label: "Configuration",
      items: [
        { label: "Settings", slug: `${root}/configuration/overview` },
        { label: "Kits", slug: `${root}/configuration/kits` },
      ],
    },
    {
      label: "Guides",
      items: [
        { label: "Arenas", slug: `${root}/guides/arenas` },
        { label: "Wagers", slug: `${root}/guides/wagers` },
      ],
    },
    {
      label: "Reference",
      items: [
        { label: "Commands", slug: `${root}/reference/commands` },
        { label: "Permissions", slug: `${root}/reference/permissions` },
        { label: "Placeholders", slug: `${root}/reference/placeholders` },
      ],
    },
  ],
};
