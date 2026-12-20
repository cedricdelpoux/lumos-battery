import {cva} from "class-variance-authority"
import {cn} from "../utils/tailwind.js"

const buttonVariants = cva(
  "inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-md text-sm font-medium " +
    "cursor-pointer transition-colors disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-50 " +
    "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background",
  {
    variants: {
      variant: {
        default: "bg-primary text-primary-foreground hover:opacity-90",
        secondary:
          "border border-input bg-background text-foreground hover:bg-accent hover:text-accent-foreground",
        ghost:
          "text-muted-foreground underline underline-offset-2 hover:text-foreground",
      },
      size: {
        default: "h-9 px-4 py-2",
        sm: "h-8 rounded-md px-3 text-xs",
      },
    },
    defaultVariants: {variant: "default", size: "default"},
  }
)

export function Button({className, variant, size, ...props}) {
  return (
    <button
      className={cn(buttonVariants({variant, size}), className)}
      {...props}
    />
  )
}
