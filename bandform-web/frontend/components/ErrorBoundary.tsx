import React from "react";

interface ErrorBoundaryProps {
  children: React.ReactNode;
}

interface ErrorBoundaryState {
  failed: boolean;
  attempt: number;
}

/**
 * Contains a rendering crash to the window (or mobile page) it happened in, so
 * one broken view can't blank the whole app. "Reload" remounts the children.
 */
export default class ErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { failed: false, attempt: 0 };

  static getDerivedStateFromError(): Partial<ErrorBoundaryState> {
    return { failed: true };
  }

  componentDidCatch(error: unknown, info: React.ErrorInfo) {
    console.error("A window crashed:", error, info.componentStack);
  }

  private reload = () => {
    this.setState((s) => ({ failed: false, attempt: s.attempt + 1 }));
  };

  render() {
    if (this.state.failed) {
      return (
        <div className="crash-panel" role="alert">
          <strong>This window hit a problem.</strong>
          <p>The rest of Bandform is fine. Reloading this window usually fixes it.</p>
          <button type="button" className="small-button" onClick={this.reload}>
            Reload
          </button>
        </div>
      );
    }
    return <React.Fragment key={this.state.attempt}>{this.props.children}</React.Fragment>;
  }
}
