const filters = [
  ["ALL", "All"],
  ["IDEA", "Ideas"],
  ["QUESTION", "Questions"],
  ["COMPLAINT", "Complaints"],
];

export default function FeedbackFilters({ category, onCategoryChange, sort, onSortChange, mode = "category" }) {
  if (mode === "sort") {
    return (
      <div className="sort-controls" role="group" aria-label="Sort feedback">
        <button type="button" aria-pressed={sort === "newest"} className={sort === "newest" ? "selected" : ""}
          onClick={() => onSortChange("newest")}>Newest first</button>
        <button type="button" aria-pressed={sort === "popular"} className={sort === "popular" ? "selected" : ""}
          onClick={() => onSortChange("popular")}>Most popular</button>
      </div>
    );
  }
  return (
    <div className="category-filters" role="group" aria-label="Filter feedback by category">
      {filters.map(([value, label]) => (
        <button
          type="button"
          key={value}
          className={category === value ? "filter-button selected" : "filter-button"}
          aria-pressed={category === value}
          onClick={() => onCategoryChange(value)}
        >
          {label}
        </button>
      ))}
    </div>
  );
}
