import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import FeedbackComposer from "./FeedbackComposer.jsx";

describe("FeedbackComposer", () => {
  it("requires feedback before submitting and sends the selected category", async () => {
    const submit = vi.fn().mockResolvedValue(undefined);
    render(<FeedbackComposer submit={submit} />);

    fireEvent.click(screen.getByRole("button", { name: "Post feedback" }));
    expect(submit).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText("Category"), { target: { value: "QUESTION" } });
    fireEvent.change(screen.getByLabelText("Your feedback"), { target: { value: "Could we meet outdoors?" } });
    fireEvent.change(screen.getByLabelText(/Name/), { target: { value: "Sam" } });
    fireEvent.click(screen.getByRole("button", { name: "Post feedback" }));

    await waitFor(() => expect(submit).toHaveBeenCalledWith({
      content: "Could we meet outdoors?",
      category: "QUESTION",
      authorName: "Sam",
    }));
    expect(screen.getByLabelText("Your feedback")).toHaveValue("");
    expect(screen.getByLabelText(/Name/)).toHaveValue("");
  });

  it("preserves the draft when posting fails", async () => {
    const submit = vi.fn().mockRejectedValue(new Error("Service unavailable"));
    render(<FeedbackComposer submit={submit} />);
    fireEvent.change(screen.getByLabelText("Your feedback"), { target: { value: "Keep this draft" } });
    fireEvent.click(screen.getByRole("button", { name: "Post feedback" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Service unavailable");
    expect(screen.getByLabelText("Your feedback")).toHaveValue("Keep this draft");
  });
});
